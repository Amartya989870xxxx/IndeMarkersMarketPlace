package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import jakarta.validation.Validator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;
    private final Validator validator;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository, Validator validator) {
        this.sellerProfileRepository = sellerProfileRepository;
        this.validator = validator;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String email = request.getEmail().trim();
        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile();
        profile.setShopName(request.getShopName().trim());
        profile.setEmail(email);
        profile.setShopDescription(ServiceInputUtils.normalizeOptionalText(request.getShopDescription()));
        profile.setMakerCategories(ServiceInputUtils.normalizeTags(request.getMakerCategories()));

        return toResponse(sellerProfileRepository.saveAndFlush(profile));
    }

    @Transactional(readOnly = true)
    public SellerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(sellerProfileRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        SellerProfile profile = getProfileOrThrow(id);
        return toResponse(profile);
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile profile = getProfileOrThrow(id);
        String email = request.getEmail().trim();
        ensureEmailAvailable(email, id);

        profile.setShopName(request.getShopName().trim());
        profile.setEmail(email);
        profile.setShopDescription(ServiceInputUtils.normalizeOptionalText(request.getShopDescription()));
        profile.setMakerCategories(ServiceInputUtils.normalizeTags(request.getMakerCategories()));

        return toResponse(sellerProfileRepository.saveAndFlush(profile));
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = getProfileOrThrow(id);

        if (request.isShopNameProvided()) {
            if (request.getShopName() == null || request.getShopName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shop name must not be null or blank");
            }
            profile.setShopName(request.getShopName().trim());
        }

        if (request.isEmailProvided()) {
            if (request.getEmail() == null || request.getEmail().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email must not be null or blank");
            }
            String email = request.getEmail().trim();
            if (!validator.validateValue(SellerProfileCreateRequest.class, "email", email).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email must be valid");
            }
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }

        if (request.isShopDescriptionProvided()) {
            profile.setShopDescription(ServiceInputUtils.normalizeOptionalText(request.getShopDescription()));
        }

        if (request.isMakerCategoriesProvided()) {
            profile.setMakerCategories(ServiceInputUtils.normalizeTags(request.getMakerCategories()));
        }

        return toResponse(sellerProfileRepository.saveAndFlush(profile));
    }

    @Transactional(readOnly = true)
    public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = ServiceInputUtils.requireNonBlankTagQuery(tag);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(sellerProfileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private SellerProfile getProfileOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller profile not found: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        sellerProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Contact email already in use: " + email
                );
            }
        });
    }

    private SellerProfilePageResponse toPageResponse(Page<SellerProfile> result) {
        List<SellerProfileResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean empty = result.getTotalElements() == 0;
        return new SellerProfilePageResponse(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                empty || result.isFirst(),
                empty || result.isLast()
        );
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(),
                profile.getShopName(),
                profile.getEmail(),
                profile.getShopDescription(),
                List.copyOf(profile.getMakerCategories())
        );
    }
}
