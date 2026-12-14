package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.persistence.WardrobeItemEntity;
import com.olaaw.wardrobefit.persistence.WardrobeItemRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/wardrobe")
public class WardrobeController {

    private final WardrobeItemRepository repository;

    public WardrobeController(WardrobeItemRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<WardrobeItemEntity> listAll() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WardrobeItemEntity addItem(@Valid @RequestBody AddWardrobeItemRequest request) {
        WardrobeItemEntity entity = new WardrobeItemEntity(
                request.brand().trim(),
                request.category(),
                request.size(),
                request.fitFeedback(),
                request.fitArea()
        );
        return repository.save(entity);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("Wardrobe item not found: " + id);
        }
        repository.deleteById(id);
    }
}
