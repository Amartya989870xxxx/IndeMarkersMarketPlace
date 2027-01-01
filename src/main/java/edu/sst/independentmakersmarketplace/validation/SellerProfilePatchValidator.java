package edu.sst.independentmakersmarketplace.validation;

import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SellerProfilePatchValidator implements ConstraintValidator<ValidSellerProfilePatch, SellerProfilePatchRequest> {

    @Override
    public boolean isValid(SellerProfilePatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }

        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (request.isShopNameProvided() && (request.getShopName() == null || request.getShopName().isBlank())) {
            addFieldError(context, "shopName", "Shop name must not be null or blank");
            valid = false;
        }

        if (request.isEmailProvided() && (request.getEmail() == null || request.getEmail().isBlank())) {
            addFieldError(context, "email", "Contact email must not be null or blank");
            valid = false;
        }

        if (request.isShopDescriptionProvided()
                && (request.getShopDescription() == null || request.getShopDescription().isBlank())) {
            addFieldError(context, "shopDescription", "Shop description must not be null or blank");
            valid = false;
        }

        if (request.isMakerCategoriesProvided() && request.getMakerCategories() == null) {
            addFieldError(context, "makerCategories", "Maker categories must not be null");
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
