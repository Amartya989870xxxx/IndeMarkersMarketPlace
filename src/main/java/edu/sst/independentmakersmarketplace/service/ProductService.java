package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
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
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product name must not be null or blank");
            }
            product.setName(request.getName().trim());
        }

        if (request.isDescriptionProvided()) {
            product.setDescription(ServiceInputUtils.normalizeOptionalText(request.getDescription()));
        }

        if (request.isCategoryTagsProvided()) {
            product.setCategoryTags(ServiceInputUtils.normalizeTags(request.getCategoryTags()));
        }

        if (request.isOwnerIdProvided()) {
            if (request.getOwnerId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must not be null");
            }
            SellerProfile owner = getOwnerOrThrow(request.getOwnerId());
            product.setOwner(owner);
        }

        return toResponse(productRepository.saveAndFlush(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchByTag(String tag) {
        String normalizedTag = ServiceInputUtils.requireNonBlankTagQuery(tag);
        return productRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByOwnerId(Long ownerId) {
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile not found: " + ownerId);
        }
        return productRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found: " + id
                ));
    }

    private SellerProfile getOwnerOrThrow(Long ownerId) {
        return sellerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller profile not found: " + ownerId
                ));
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
