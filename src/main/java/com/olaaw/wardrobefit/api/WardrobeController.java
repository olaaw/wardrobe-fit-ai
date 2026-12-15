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
import org.springframework.web.bind.annotation.RequestHeader;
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
    public List<WardrobeItemEntity> listAll(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        return repository.findAllByVisitorIdOrderByCreatedAtDesc(visitorId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WardrobeItemEntity addItem(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @Valid @RequestBody AddWardrobeItemRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        WardrobeItemEntity entity = new WardrobeItemEntity(
                visitorId,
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
    public void deleteItem(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @PathVariable Long id
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        if (!repository.existsByIdAndVisitorId(id, visitorId)) {
            throw new EntityNotFoundException("Wardrobe item not found: " + id);
        }
        repository.deleteById(id);
    }
}
