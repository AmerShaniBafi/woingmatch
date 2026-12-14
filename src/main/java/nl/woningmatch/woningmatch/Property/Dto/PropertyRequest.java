package nl.woningmatch.woningmatch.Property.Dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class PropertyRequest {

    @NotBlank(message = "Titel is verplicht")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Omschrijving is verplicht")
    private String description;

    @NotBlank(message = "Adres is verplicht")
    @Size(max = 255)
    private String address;

    @NotNull(message = "Huurprijs is verplicht")
    @DecimalMin(value = "0.01", message = "Huurprijs moet groter zijn dan 0")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal rent;

    @NotBlank(message = "Locatie is verplicht")
    @Size(max = 255)
    private String location;

    @NotNull(message = "Aantal slaapkamers is verplicht")
    @Min(value = 0, message = "Aantal slaapkamers moet 0 of hoger zijn")
    private Integer bedrooms;

    @NotNull(message = "Oppervlakte is verplicht")
    @Min(value = 1, message = "Oppervlakte moet groter zijn dan 0")
    private Integer area;

    @NotBlank(message = "Energielabel is verplicht")
    @Size(max = 255)
    private String energyLabel;

    @NotNull(message = "Parkeren moet ingevuld zijn")
    private Boolean parking;

    @NotNull(message = "Balkon moet ingevuld zijn")
    private Boolean balcony;

    public PropertyRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public BigDecimal getRent() {
        return rent;
    }

    public void setRent(BigDecimal rent) {
        this.rent = rent;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getBedrooms() {
        return bedrooms;
    }

    public void setBedrooms(Integer bedrooms) {
        this.bedrooms = bedrooms;
    }

    public Integer getArea() {
        return area;
    }

    public void setArea(Integer area) {
        this.area = area;
    }

    public String getEnergyLabel() {
        return energyLabel;
    }

    public void setEnergyLabel(String energyLabel) {
        this.energyLabel = energyLabel;
    }

    public Boolean getParking() {
        return parking;
    }

    public void setParking(Boolean parking) {
        this.parking = parking;
    }

    public Boolean getBalcony() {
        return balcony;
    }

    public void setBalcony(Boolean balcony) {
        this.balcony = balcony;
    }
}