package nl.woningmatch.woningmatch.Property.Service;

import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import nl.woningmatch.woningmatch.Property.Model.PropertyImageModel;
import nl.woningmatch.woningmatch.Property.Repository.PropertyRepository;
import nl.woningmatch.woningmatch.Property.Repository.PropertyImageRepository;

import nl.woningmatch.woningmatch.Storage.Model.UploadedImage;
import nl.woningmatch.woningmatch.Storage.Service.CloudinaryService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PropertyImageService {

    private static final int MAX_IMAGES = 10;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final List<String> ALLOWED_CONTENT_TYPES = List.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final PropertyRepository propertyRepository;
    private final PropertyImageRepository propertyImageRepository;
    private final CloudinaryService cloudinaryService;

    public PropertyImageService(
            PropertyRepository propertyRepository,
            PropertyImageRepository propertyImageRepository,
            CloudinaryService cloudinaryService
    ) {
        this.propertyRepository = propertyRepository;
        this.propertyImageRepository = propertyImageRepository;
        this.cloudinaryService = cloudinaryService;
    }

    @Transactional
    public PropertyImageModel addImage(
            Long propertyId,
            MultipartFile file
    ) {

        validateImage(file);

        PropertyModel property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Woning niet gevonden"
                ));

        if (property.getImages().size() >= MAX_IMAGES) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Een woning mag maximaal 10 foto's hebben"
            );
        }

        int displayOrder = property.getImages()
                .stream()
                .mapToInt(PropertyImageModel::getDisplayOrder)
                .max()
                .orElse(-1) + 1;

        UploadedImage uploadedImage = cloudinaryService.uploadImage(
                file,
                "woningmatch/properties/" + propertyId
        );

        try {
            property.addImage(
                    uploadedImage.imageUrl(),
                    uploadedImage.publicId(),
                    displayOrder
            );

            PropertyImageModel image = property.getImages()
                    .stream()
                    .filter(item -> item.getPublicId()
                            .equals(uploadedImage.publicId()))
                    .findFirst()
                    .orElseThrow();

            return propertyImageRepository.saveAndFlush(image);

        } catch (RuntimeException exception) {

            try {
                cloudinaryService.deleteImage(
                        uploadedImage.publicId()
                );
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    @Transactional
    public void deleteImage(
            Long propertyId,
            Long imageId
    ) {

        PropertyModel property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Woning niet gevonden"
                ));

        PropertyImageModel image = propertyImageRepository
                .findByIdAndPropertyId(imageId, propertyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Foto niet gevonden"
                ));

        cloudinaryService.deleteImage(image.getPublicId());

        property.removeImage(image);
    }

    private void validateImage(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Afbeelding is verplicht"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Afbeelding mag maximaal 5 MB zijn"
            );
        }

        if (file.getContentType() == null
                || !ALLOWED_CONTENT_TYPES.contains(
                file.getContentType()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Alleen JPEG, PNG en WebP zijn toegestaan"
            );
        }
    }
}