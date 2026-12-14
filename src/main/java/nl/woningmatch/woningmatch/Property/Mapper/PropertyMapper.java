package nl.woningmatch.woningmatch.Property.Mapper;

import nl.woningmatch.woningmatch.Property.Dto.PropertyRequest;
import nl.woningmatch.woningmatch.Property.Dto.PropertyResponse;
import nl.woningmatch.woningmatch.Property.Dto.PropertyImageResponse;
import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import nl.woningmatch.woningmatch.Property.Model.PropertyImageModel;

import java.util.Comparator;
import java.util.List;

public class PropertyMapper {

    public static PropertyModel mapToEntity(PropertyRequest request) {

        return new PropertyModel(
                request.getTitle(),
                request.getDescription(),
                request.getAddress(),
                request.getRent(),
                request.getLocation(),
                request.getBedrooms(),
                request.getArea(),
                request.getEnergyLabel(),
                request.getParking(),
                request.getBalcony()
        );
    }

    public static PropertyResponse mapToDto(PropertyModel property) {

        List<PropertyImageResponse> images = property.getImages()
                .stream()
                .sorted(Comparator.comparing(
                        PropertyImageModel::getDisplayOrder
                ))
                .map(PropertyMapper::mapImageToDto)
                .toList();

        return new PropertyResponse(
                property.getId(),
                property.getTitle(),
                property.getDescription(),
                property.getAddress(),
                property.getRent(),
                property.getLocation(),
                property.getBedrooms(),
                property.getArea(),
                property.getEnergyLabel(),
                property.getParking(),
                property.getBalcony(),
                images
        );
    }

    public static PropertyImageResponse mapImageToDto(
            PropertyImageModel image
    ) {

        return new PropertyImageResponse(
                image.getId(),
                image.getImageUrl(),
                image.getDisplayOrder()
        );
    }
}