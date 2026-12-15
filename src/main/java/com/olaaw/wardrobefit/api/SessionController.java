package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.persistence.RecommendationHistoryRepository;
import com.olaaw.wardrobefit.persistence.UserProfileRepository;
import com.olaaw.wardrobefit.persistence.WardrobeItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/session")
public class SessionController {

    private final WardrobeItemRepository wardrobeRepository;
    private final RecommendationHistoryRepository historyRepository;
    private final UserProfileRepository profileRepository;

    public SessionController(
            WardrobeItemRepository wardrobeRepository,
            RecommendationHistoryRepository historyRepository,
            UserProfileRepository profileRepository
    ) {
        this.wardrobeRepository = wardrobeRepository;
        this.historyRepository = historyRepository;
        this.profileRepository = profileRepository;
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void clearVisitorSession(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        wardrobeRepository.deleteByVisitorId(visitorId);
        historyRepository.deleteByVisitorId(visitorId);
        profileRepository.deleteByVisitorId(visitorId);
    }
}
