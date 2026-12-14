package nl.woningmatch.woningmatch.Property.Dto;

import java.math.BigDecimal;
import java.util.List;

public class PropertyResponse {

    private final Long id;
    private final String title;
    private final String description;
    private final String address;
    private final BigDecimal rent;
    private final String location;
    private final Integer bedrooms;
    private final Integer area;
    private final String energyLabel;
    private final Boolean parking;
    private final Boolean balcony;
    private final List<PropertyImageResponse> images;

    public PropertyResponse(
            Long id,
            String title,
            String description,
            String address,
            BigDecimal rent,
            String location,
            Integer bedrooms,
            Integer area,
            String energyLabel,
            Boolean parking,
            Boolean balcony,
            List<PropertyImageResponse> images
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.address = address;
        this.rent = rent;
        this.location = location;
        this.bedrooms = bedrooms;
        this.area = area;
        this.energyLabel = energyLabel;
        this.parking = parking;
        this.balcony = balcony;
        this.images = List.copyOf(images);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getAddress() {
        return address;
    }

    public BigDecimal getRent() {
        return rent;
    }

    public String getLocation() {
        return location;
    }

    public Integer getBedrooms() {
        return bedrooms;
    }

    public Integer getArea() {
        return area;
    }

    public String getEnergyLabel() {
        return energyLabel;
    }

    public Boolean getParking() {
        return parking;
    }

    public Boolean getBalcony() {
        return balcony;
    }

    public List<PropertyImageResponse> getImages() {
        return images;
    }
}