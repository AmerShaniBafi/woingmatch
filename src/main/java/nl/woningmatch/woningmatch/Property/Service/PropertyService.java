package nl.woningmatch.woningmatch.Property.Service;

import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import nl.woningmatch.woningmatch.Property.Repository.PropertyRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PropertyService {

    private final PropertyRepository propertyRepository;

    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public PropertyModel createProperty(PropertyModel property) {

        validateProperty(property);

        return propertyRepository.save(property);
    }

    @Transactional(readOnly = true)
    public List<PropertyModel> getAllProperties() {

        List<PropertyModel> properties = propertyRepository.findAll();

        // Initialiseer de foto's binnen de actieve transactie.
        properties.forEach(PropertyModel::getImages);

        return properties;
    }

    @Transactional(readOnly = true)
    public PropertyModel getProperty(Long propertyId) {

        PropertyModel property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Woning niet gevonden"
                ));

        // Initialiseer de foto's binnen de actieve transactie.
        property.getImages();

        return property;
    }

    @Transactional
    public PropertyModel updateProperty(
            Long propertyId,
            PropertyModel updatedProperty
    ) {

        validateProperty(updatedProperty);

        PropertyModel property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Woning niet gevonden"
                ));

        property.updateProperty(
                updatedProperty.getTitle(),
                updatedProperty.getDescription(),
                updatedProperty.getAddress(),
                updatedProperty.getRent(),
                updatedProperty.getLocation(),
                updatedProperty.getBedrooms(),
                updatedProperty.getArea(),
                updatedProperty.getEnergyLabel(),
                updatedProperty.getParking(),
                updatedProperty.getBalcony()
        );

        property.getImages();

        return property;
    }

    @Transactional
    public void deleteProperty(Long propertyId) {

        PropertyModel property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Woning niet gevonden"
                ));

        // Tijdelijke bescherming totdat Cloudinary is geïmplementeerd.
        if (!property.getImages().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Verwijder eerst de foto's van deze woning"
            );
        }

        propertyRepository.delete(property);
    }

    private void validateProperty(PropertyModel property) {

        if (property == null) {
            throw badRequest("Woninggegevens zijn verplicht");
        }

        if (property.getTitle() == null
                || property.getTitle().isBlank()
                || property.getTitle().length() > 255) {
            throw badRequest("Ongeldige titel");
        }

        if (property.getDescription() == null
                || property.getDescription().isBlank()) {
            throw badRequest("Omschrijving is verplicht");
        }

        if (property.getAddress() == null
                || property.getAddress().isBlank()
                || property.getAddress().length() > 255) {
            throw badRequest("Ongeldig adres");
        }

        if (property.getRent() == null
                || property.getRent().signum() <= 0
                || property.getRent().scale() > 2
                || property.getRent().precision()
                - property.getRent().scale() > 8) {
            throw badRequest("Ongeldige huurprijs");
        }

        if (property.getLocation() == null
                || property.getLocation().isBlank()
                || property.getLocation().length() > 255) {
            throw badRequest("Ongeldige locatie");
        }

        if (property.getBedrooms() == null
                || property.getBedrooms() < 0) {
            throw badRequest(
                    "Aantal slaapkamers moet 0 of hoger zijn"
            );
        }

        if (property.getArea() == null
                || property.getArea() <= 0) {
            throw badRequest(
                    "Oppervlakte moet groter zijn dan 0"
            );
        }

        if (property.getEnergyLabel() == null
                || property.getEnergyLabel().isBlank()
                || property.getEnergyLabel().length() > 255) {
            throw badRequest("Ongeldig energielabel");
        }

        if (property.getParking() == null
                || property.getBalcony() == null) {
            throw badRequest(
                    "Parkeren en balkon moeten ingevuld zijn"
            );
        }
    }

    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}