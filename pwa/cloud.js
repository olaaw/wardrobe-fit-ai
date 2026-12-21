(() => {
  'use strict';

  const SUPABASE_URL = 'https://hrnegzivbzauotbgvxaj.supabase.co';
  const SUPABASE_KEY = 'sb_publishable_XmGlmCnXmgRu4XjlgCeJ-A_WcE19OlV';
  const SUPABASE_SDK_URL = 'https://cdn.jsdelivr.net/npm/@supabase/supabase-js@2.49.4/dist/umd/supabase.min.js';
  const TABLE_NAME = 'wardrobe_state';
  const SIGNALS_TABLE_NAME = 'brand_fit_signals';
  const CALIBRATION_SUMMARY_TABLE = 'brand_calibration_summary';
  const CALIBRATION_CACHE_KEY = 'wardrobe_global_calibration_v1';
  const PENDING_PUSH_KEY = 'wardrobe_cloud_pending_push';
  const LOCAL_UPDATED_KEY = 'wardrobe_local_updated_at';

  let client = null;
  let sdkLoadPromise = null;

  function ensureSupabaseSdk() {
    if (typeof window.supabase !== 'undefined' && typeof window.supabase.createClient === 'function') {
      return Promise.resolve(true);
    }
    if (!navigator.onLine) {
      return Promise.resolve(false);
    }
    if (sdkLoadPromise) return sdkLoadPromise;
    sdkLoadPromise = new Promise((resolve) => {
      const script = document.createElement('script');
      script.src = SUPABASE_SDK_URL;
      script.async = true;
      const timer = setTimeout(() => resolve(false), 8000);
      script.onload = () => {
        clearTimeout(timer);
        resolve(typeof window.supabase !== 'undefined');
      };
      script.onerror = () => {
        clearTimeout(timer);
        sdkLoadPromise = null;
        resolve(false);
      };
      document.head.appendChild(script);
    });
    return sdkLoadPromise;
  }
  let currentUser = null;
  let realtimeChannel = null;
  let pushTimer = null;
  let lastSyncAt = null;
  let syncStatus = 'local'; // local | syncing | synced | offline | error
  let pendingOfflinePush = localStorage.getItem(PENDING_PUSH_KEY) === '1';
  let lastSentSyncId = null;

  function markPendingPush(pending, touchLocalTimestamp = false) {
    pendingOfflinePush = pending;
    try {
      if (pending) {
        localStorage.setItem(PENDING_PUSH_KEY, '1');
      } else {
        localStorage.removeItem(PENDING_PUSH_KEY);
      }
      if (touchLocalTimestamp) {
        localStorage.setItem(LOCAL_UPDATED_KEY, new Date().toISOString());
      }
    } catch {
      // ignore storage errors
    }
  }

  function getLocalUpdatedAtMs() {
    try {
      const raw = localStorage.getItem(LOCAL_UPDATED_KEY);
      if (!raw) return 0;
      const ms = Date.parse(raw);
      return Number.isFinite(ms) ? ms : 0;
    } catch {
      return 0;
    }
  }

  let callbacks = {
    getState: () => null,
    applyRemoteState: () => {},
    onStatusChange: () => {},
    onGlobalCalibrationLoaded: () => {}
  };

  function getClient() {
    if (client) return client;
    if (typeof window.supabase !== 'undefined' && typeof window.supabase.createClient === 'function') {
      client = window.supabase.createClient(SUPABASE_URL, SUPABASE_KEY, {
        auth: {
          persistSession: true,
          autoRefreshToken: true,
          detectSessionInUrl: true
        }
      });
    }
    return client;
  }

  function setStatus(status, extra = '') {
    syncStatus = status;
    callbacks.onStatusChange({
      status,
      user: currentUser,
      lastSyncAt,
      extra
    });
  }

  function buildCloudState(stateObj) {
    return {
      wardrobe: Array.isArray(stateObj.wardrobe) ? stateObj.wardrobe : [],
      profile: stateObj.profile || {},
      history: Array.isArray(stateObj.history) ? stateObj.history : [],
      customBrands: Array.isArray(stateObj.customBrands) ? stateObj.customBrands : [],
      deletedWardrobeIds: Array.isArray(stateObj.deletedWardrobeIds) ? stateObj.deletedWardrobeIds.slice(0, 60) : [],
      genderMode: stateObj.genderMode === 'MEN' ? 'MEN' : 'WOMEN'
    };
  }

  function mergeItemsById(primaryList, secondaryList, deletedIdsSet = new Set(), maxItems = 200) {
    const map = new Map();
    const result = [];
    for (const item of (Array.isArray(primaryList) ? primaryList : [])) {
      if (!item || typeof item !== 'object') continue;
      const key = item.id || `${item.brand}_${item.category}_${item.size}_${item.createdAt || ''}`;
      if (deletedIdsSet.has(key) || map.has(key)) continue;
      map.set(key, item);
      result.push(item);
    }
    for (const item of (Array.isArray(secondaryList) ? secondaryList : [])) {
      if (!item || typeof item !== 'object') continue;
      const key = item.id || `${item.brand}_${item.category}_${item.size}_${item.createdAt || ''}`;
      if (deletedIdsSet.has(key) || map.has(key)) continue;
      map.set(key, item);
      result.push(item);
    }
    return result.slice(0, maxItems);
  }

  function mergeCloudStates(preferred, other) {
    const pref = buildCloudState(preferred || {});
    const alt = buildCloudState(other || {});
    const deletedWardrobeIds = Array.from(new Set([...pref.deletedWardrobeIds, ...alt.deletedWardrobeIds])).slice(0, 60);
    const deletedSet = new Set(deletedWardrobeIds);
    return {
      wardrobe: mergeItemsById(pref.wardrobe, alt.wardrobe, deletedSet, 250),
      profile: { ...alt.profile, ...Object.fromEntries(Object.entries(pref.profile).filter(([, v]) => v != null && v !== 'UNKNOWN')) },
      history: mergeItemsById(pref.history, alt.history, new Set(), 100),
      customBrands: Array.from(new Set([...pref.customBrands, ...alt.customBrands])),
      deletedWardrobeIds,
      genderMode: pref.genderMode || alt.genderMode || 'WOMEN'
    };
  }

  function hasMeaningfulData(cloudState) {
    if (!cloudState || typeof cloudState !== 'object') return false;
    if (Array.isArray(cloudState.wardrobe) && cloudState.wardrobe.length > 0) return true;
    if (Array.isArray(cloudState.history) && cloudState.history.length > 0) return true;
    const p = cloudState.profile || {};
    return Boolean(
      p.heightCm || p.braBandEu || p.bustCm || p.waistCm || p.hipsCm ||
      (p.bodyType && p.bodyType !== 'UNKNOWN') ||
      (p.colorUndertone && p.colorUndertone !== 'UNKNOWN') ||
      (p.colorSeason && p.colorSeason !== 'UNKNOWN')
    );
  }

  async function pushStateNow() {
    const sb = getClient();
    if (!sb || !currentUser) return;
    if (!navigator.onLine) {
      markPendingPush(true, true);
      setStatus('offline');
      return;
    }
    const stateObj = callbacks.getState();
    if (!stateObj) return;

    setStatus('syncing');
    try {
      const syncId = `${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
      lastSentSyncId = syncId;
      const payload = buildCloudState(stateObj);
      const nowIso = new Date().toISOString();
      const { error } = await sb.from(TABLE_NAME).upsert(
        {
          user_id: currentUser.id,
          state: payload,
          last_sync_id: syncId,
          updated_at: nowIso
        },
        { onConflict: 'user_id' }
      );
      if (error) throw error;
      markPendingPush(false);
      try { localStorage.setItem(LOCAL_UPDATED_KEY, nowIso); } catch {}
      lastSyncAt = new Date();
      setStatus('synced');
    } catch (err) {
      console.error('WardrobeCloud push error:', err);
      markPendingPush(true);
      setStatus('error', err.message || 'Błąd synchronizacji');
    }
  }

  function schedulePush() {
    markPendingPush(true, true);
    if (!currentUser) return;
    if (!navigator.onLine) {
      setStatus('offline');
      return;
    }
    clearTimeout(pushTimer);
    pushTimer = setTimeout(() => {
      pushStateNow();
    }, 650);
  }

  async function pullOrInitCloudState() {
    const sb = getClient();
    if (!sb || !currentUser) return;
    setStatus('syncing');
    try {
      const { data, error } = await sb
        .from(TABLE_NAME)
        .select('state, last_sync_id, updated_at')
        .eq('user_id', currentUser.id)
        .maybeSingle();

      if (error) throw error;

      const localState = callbacks.getState();
      const remoteUpdatedMs = data?.updated_at ? Date.parse(data.updated_at) : 0;
      const localUpdatedMs = getLocalUpdatedAtMs();
      const hasNewerOfflineLocalEdits = pendingOfflinePush
        && hasMeaningfulData(localState)
        && localUpdatedMs > (Number.isFinite(remoteUpdatedMs) ? remoteUpdatedMs : 0);

      if (hasNewerOfflineLocalEdits) {
        if (data && data.state && hasMeaningfulData(data.state)) {
          const merged = mergeCloudStates(localState, data.state);
          callbacks.applyRemoteState(merged);
        }
        await pushStateNow();
      } else if (data && data.state && (hasMeaningfulData(data.state) || !hasMeaningfulData(localState))) {
        const nextState = (pendingOfflinePush && hasMeaningfulData(localState))
          ? mergeCloudStates(data.state, localState)
          : data.state;
        callbacks.applyRemoteState(nextState);
        if (pendingOfflinePush && hasMeaningfulData(localState)) {
          await pushStateNow();
        } else {
          markPendingPush(false);
          if (data.updated_at) {
            try { localStorage.setItem(LOCAL_UPDATED_KEY, data.updated_at); } catch {}
          }
          lastSyncAt = new Date();
          setStatus('synced');
        }
      } else {
        await pushStateNow();
      }
    } catch (err) {
      console.error('WardrobeCloud pull error:', err);
      setStatus('error', err.message || 'Nie udało się pobrać danych');
    }
  }

  function unsubscribeRealtime() {
    const sb = getClient();
    if (realtimeChannel && sb) {
      sb.removeChannel(realtimeChannel);
    }
    realtimeChannel = null;
  }

  function subscribeRealtime() {
    const sb = getClient();
    if (!sb || !currentUser) return;
    unsubscribeRealtime();
    realtimeChannel = sb
      .channel(`wardrobe_state_${currentUser.id}`)
      .on(
        'postgres_changes',
        {
          event: '*',
          schema: 'public',
          table: TABLE_NAME,
          filter: `user_id=eq.${currentUser.id}`
        },
        (payload) => {
          const row = payload?.new;
          if (!row || !row.state) return;
          if (row.last_sync_id && row.last_sync_id === lastSentSyncId) return;
          callbacks.applyRemoteState(row.state);
          lastSyncAt = new Date();
          setStatus('synced');
        }
      )
      .subscribe();
  }

  async function handleSignedIn(user) {
    currentUser = user;
    await pullOrInitCloudState();
    subscribeRealtime();
  }

  function handleSignedOut() {
    currentUser = null;
    unsubscribeRealtime();
    lastSyncAt = null;
    markPendingPush(false);
    setStatus('local');
  }

  async function init(cbs) {
    callbacks = { ...callbacks, ...cbs };
    setStatus('local');

    window.addEventListener('online', async () => {
      await connectClientAndAuth();
      if (currentUser) {
        if (pendingOfflinePush) {
          pushStateNow();
        } else {
          pullOrInitCloudState();
        }
      }
    });

    window.addEventListener('offline', () => {
      if (currentUser) setStatus('offline');
    });

    await connectClientAndAuth();
  }

  let authListenerAttached = false;

  async function connectClientAndAuth() {
    const ok = await ensureSupabaseSdk();
    if (!ok) {
      setStatus(navigator.onLine ? 'local' : 'offline');
      return null;
    }
    const sb = getClient();
    if (!sb) {
      setStatus('local');
      return null;
    }

    try {
      const { data } = await sb.auth.getSession();
      if (data?.session?.user) {
        if (!currentUser || currentUser.id !== data.session.user.id) {
          await handleSignedIn(data.session.user);
        }
      } else {
        setStatus('local');
      }
      fetchGlobalBrandCalibration().catch(() => {});
    } catch (err) {
      console.error('WardrobeCloud init error:', err);
      setStatus('offline');
    }

    if (!authListenerAttached) {
      authListenerAttached = true;
      sb.auth.onAuthStateChange(async (event, session) => {
        if (event === 'SIGNED_IN' && session?.user) {
          if (!currentUser || currentUser.id !== session.user.id) {
            await handleSignedIn(session.user);
          }
        } else if (event === 'SIGNED_OUT') {
          handleSignedOut();
        }
      });
    }
    return sb;
  }

  async function signIn(email, password) {
    await ensureSupabaseSdk();
    const sb = getClient();
    if (!sb) throw new Error('Brak połączenia z chmurą (sprawdź internet)');
    const { data, error } = await sb.auth.signInWithPassword({ email, password });
    if (error) throw error;
    if (data?.user) {
      await handleSignedIn(data.user);
    }
    return data;
  }

  async function signUp(email, password) {
    await ensureSupabaseSdk();
    const sb = getClient();
    if (!sb) throw new Error('Brak połączenia z chmurą (sprawdź internet)');
    const { data, error } = await sb.auth.signUp({ email, password });
    if (error) throw error;
    if (data?.session?.user) {
      await handleSignedIn(data.session.user);
      return { needsEmailConfirm: false };
    }
    return { needsEmailConfirm: true };
  }

  async function signOut() {
    const sb = getClient();
    if (!sb) return;
    await sb.auth.signOut();
    handleSignedOut();
  }

  function getCachedGlobalCalibration() {
    try {
      const raw = localStorage.getItem(CALIBRATION_CACHE_KEY);
      if (!raw) return [];
      const parsed = JSON.parse(raw);
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }

  async function fetchGlobalBrandCalibration() {
    if (!navigator.onLine) return getCachedGlobalCalibration();
    const ok = await ensureSupabaseSdk();
    if (!ok) return getCachedGlobalCalibration();
    const sb = getClient();
    if (!sb) return getCachedGlobalCalibration();
    try {
      const { data, error } = await sb
        .from(CALIBRATION_SUMMARY_TABLE)
        .select('brand_key, signals_count, returns_count, calibrated_delta');
      if (error) throw error;
      const rows = Array.isArray(data) ? data : [];
      try { localStorage.setItem(CALIBRATION_CACHE_KEY, JSON.stringify(rows)); } catch {}
      callbacks.onGlobalCalibrationLoaded(rows);
      return rows;
    } catch (err) {
      console.warn('WardrobeCloud calibration fetch skipped:', err?.message || err);
      return getCachedGlobalCalibration();
    }
  }

  async function submitBrandFitSignal({ sourceEntryId, brand, category, size, outcome, returned = false }) {
    if (!navigator.onLine || !currentUser) return false;
    const cleanBrand = String(brand || '').trim();
    const cleanEntryId = String(sourceEntryId || '').trim();
    const cleanOutcome = String(outcome || '').trim().toUpperCase();
    const cleanCategory = String(category || '').trim().toUpperCase();
    const cleanSize = String(size || '').trim().toUpperCase();
    if (!cleanBrand || cleanBrand.toUpperCase() === 'UNKNOWN' || !cleanEntryId) return false;
    if (!['PASUJE', 'ZA_CIASNE', 'ZA_LUZNE'].includes(cleanOutcome)) return false;

    const sb = getClient();
    if (!sb) return false;
    try {
      const { error } = await sb.from(SIGNALS_TABLE_NAME).upsert(
        {
          user_id: currentUser.id,
          source_entry_id: cleanEntryId,
          brand: cleanBrand.slice(0, 80),
          category: cleanCategory,
          size: cleanSize,
          outcome: cleanOutcome,
          returned: Boolean(returned),
          updated_at: new Date().toISOString()
        },
        { onConflict: 'user_id,source_entry_id' }
      );
      if (error) throw error;
      fetchGlobalBrandCalibration().catch(() => {});
      return true;
    } catch (err) {
      console.warn('WardrobeCloud signal submit error:', err?.message || err);
      return false;
    }
  }

  async function deleteOwnBrandFitSignals() {
    if (!navigator.onLine || !currentUser) return false;
    const sb = getClient();
    if (!sb) return false;
    const { error } = await sb.from(SIGNALS_TABLE_NAME).delete().eq('user_id', currentUser.id);
    if (error) throw error;
    fetchGlobalBrandCalibration().catch(() => {});
    return true;
  }

  window.WardrobeCloud = {
    init,
    signIn,
    signUp,
    signOut,
    schedulePush,
    pushStateNow,
    pullOrInitCloudState,
    getCachedGlobalCalibration,
    fetchGlobalBrandCalibration,
    submitBrandFitSignal,
    deleteOwnBrandFitSignals,
    getUser: () => currentUser,
    getStatus: () => ({ status: syncStatus, user: currentUser, lastSyncAt })
  };
})();
