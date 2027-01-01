package edu.sst.independentmakersmarketplace.validation;

import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ProductPatchValidator implements ConstraintValidator<ValidProductPatch, ProductPatchRequest> {

    @Override
    public boolean isValid(ProductPatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }

        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (request.isNameProvided() && (request.getName() == null || request.getName().isBlank())) {
            addFieldError(context, "name", "Product name must not be null or blank");
            valid = false;
        }

        if (request.isDescriptionProvided()
                && (request.getDescription() == null || request.getDescription().isBlank())) {
            addFieldError(context, "description", "Product description must not be null or blank");
            valid = false;
        }

        if (request.isCategoryTagsProvided() && request.getCategoryTags() == null) {
            addFieldError(context, "categoryTags", "Category tags must not be null");
            valid = false;
        }

        if (request.isOwnerIdProvided() && request.getOwnerId() == null) {
            addFieldError(context, "ownerId", "Owner ID must not be null");
            valid = false;
        }

        return valid;
    }

    private void addFieldError(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(field)
                .addConstraintViolation();
    }
}
