package nl.woningmatch.woningmatch.Property.Api;

import jakarta.validation.Valid;

import nl.woningmatch.woningmatch.Property.Dto.PropertyRequest;
import nl.woningmatch.woningmatch.Property.Dto.PropertyResponse;
import nl.woningmatch.woningmatch.Property.Dto.PropertyImageResponse;
import nl.woningmatch.woningmatch.Property.Mapper.PropertyMapper;
import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import nl.woningmatch.woningmatch.Property.Model.PropertyImageModel;
import nl.woningmatch.woningmatch.Property.Service.PropertyService;
import nl.woningmatch.woningmatch.Property.Service.PropertyImageService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private final PropertyService propertyService;
    private final PropertyImageService propertyImageService;

    public PropertyController(
            PropertyService propertyService,
            PropertyImageService propertyImageService
    ) {
        this.propertyService = propertyService;
        this.propertyImageService = propertyImageService;
    }

    @PostMapping
    public ResponseEntity<PropertyResponse> createProperty(
            @Valid @RequestBody PropertyRequest request
    ) {

        PropertyModel property = PropertyMapper.mapToEntity(request);

        PropertyModel createdProperty = propertyService.createProperty(property);

        PropertyResponse response = PropertyMapper.mapToDto(createdProperty);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<PropertyResponse>> getAllProperties() {

        List<PropertyModel> properties =
                propertyService.getAllProperties();

        List<PropertyResponse> response = properties
                .stream()
                .map(PropertyMapper::mapToDto)
                .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{propertyId}")
    public ResponseEntity<PropertyResponse> getProperty(
            @PathVariable Long propertyId
    ) {

        PropertyModel property =
                propertyService.getProperty(propertyId);

        PropertyResponse response =
                PropertyMapper.mapToDto(property);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{propertyId}")
    public ResponseEntity<PropertyResponse> updateProperty(
            @PathVariable Long propertyId,
            @Valid @RequestBody PropertyRequest request
    ) {

        PropertyModel property =
                PropertyMapper.mapToEntity(request);

        PropertyModel updatedProperty =
                propertyService.updateProperty(propertyId, property);

        PropertyResponse response =
                PropertyMapper.mapToDto(updatedProperty);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{propertyId}")
    public ResponseEntity<Void> deleteProperty(
            @PathVariable Long propertyId
    ) {

        propertyService.deleteProperty(propertyId);

        return ResponseEntity.noContent().build();
    }

    @PostMapping(
            value = "/{propertyId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<PropertyImageResponse> addImage(
            @PathVariable Long propertyId,
            @RequestParam("file") MultipartFile file
    ) {

        PropertyImageModel image = propertyImageService.addImage(propertyId, file);

        PropertyImageResponse response = PropertyMapper.mapImageToDto(image);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @DeleteMapping("/{propertyId}/images/{imageId}")
    public ResponseEntity<Void> deleteImage(
            @PathVariable Long propertyId,
            @PathVariable Long imageId
    ) {

        propertyImageService.deleteImage(propertyId, imageId);

        return ResponseEntity.noContent().build();
    }
}