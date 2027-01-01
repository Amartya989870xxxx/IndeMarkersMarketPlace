package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        SellerProfile owner = getOwnerOrThrow(request.getOwnerId());

        Product product = new Product();
        product.setName(request.getName().trim());
        product.setDescription(ServiceInputUtils.normalizeOptionalText(request.getDescription()));
        product.setCategoryTags(ServiceInputUtils.normalizeTags(request.getCategoryTags()));
        product.setOwner(owner);

        return toResponse(productRepository.saveAndFlush(product));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(productRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        Product product = getProductOrThrow(id);
        return toResponse(product);
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product product = getProductOrThrow(id);
        SellerProfile owner = getOwnerOrThrow(request.getOwnerId());

        product.setName(request.getName().trim());
        product.setDescription(ServiceInputUtils.normalizeOptionalText(request.getDescription()));
        product.setCategoryTags(ServiceInputUtils.normalizeTags(request.getCategoryTags()));
        product.setOwner(owner);

        return toResponse(productRepository.saveAndFlush(product));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = getProductOrThrow(id);

        if (request.isNameProvided()) {
            if (request.getName() == null || request.getName().isBlank()) {
                throw new InvalidRequestException("Product name must not be null or blank");
            }
            product.setName(request.getName().trim());
        }

        if (request.isDescriptionProvided()) {
            if (request.getDescription() == null || request.getDescription().isBlank()) {
                throw new InvalidRequestException("Product description must not be null or blank");
            }
            product.setDescription(ServiceInputUtils.normalizeOptionalText(request.getDescription()));
        }

        if (request.isCategoryTagsProvided()) {
            if (request.getCategoryTags() == null) {
                throw new InvalidRequestException("Category tags must not be null");
            }
            product.setCategoryTags(ServiceInputUtils.normalizeTags(request.getCategoryTags()));
        }

        if (request.isOwnerIdProvided()) {
            if (request.getOwnerId() == null) {
                throw new InvalidRequestException("Owner ID must not be null");
            }
            SellerProfile owner = getOwnerOrThrow(request.getOwnerId());
            product.setOwner(owner);
        }

        return toResponse(productRepository.saveAndFlush(product));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = ServiceInputUtils.requireNonBlankTagQuery(tag);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(productRepository.findDistinctByTag(normalizedTag, pageable));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new SellerProfileNotFoundException("Seller profile not found: " + ownerId);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(productRepository.findByOwner_Id(ownerId, pageable));
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));
    }

    private SellerProfile getOwnerOrThrow(Long ownerId) {
        return sellerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new SellerProfileNotFoundException("Seller profile not found: " + ownerId));
    }

    private ProductPageResponse toPageResponse(Page<Product> result) {
        List<ProductResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean empty = result.getTotalElements() == 0;
        return new ProductPageResponse(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                empty || result.isFirst(),
                empty || result.isLast()
        );
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                List.copyOf(product.getCategoryTags()),
                product.getOwner().getId()
        );
    }
}
