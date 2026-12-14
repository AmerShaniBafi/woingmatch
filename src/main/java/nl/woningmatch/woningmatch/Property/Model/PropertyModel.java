package nl.woningmatch.woningmatch.Property.Model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "properties")
public class PropertyModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "rent", nullable = false, precision = 10, scale = 2)
    private BigDecimal rent;

    @Column(name = "location", nullable = false)
    private String location;

    @Column(name = "bedrooms", nullable = false)
    private Integer bedrooms;

    @Column(name = "area", nullable = false)
    private Integer area;

    @Column(name = "energy_label", nullable = false)
    private String energyLabel;

    @Column(name = "parking_available", nullable = false)
    private Boolean parking;

    @Column(name = "balcony_available", nullable = false)
    private Boolean balcony;

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<PropertyImageModel> images = new ArrayList<>();

    protected PropertyModel() {
    }

    public PropertyModel(
            String title,
            String description,
            String address,
            BigDecimal rent,
            String location,
            Integer bedrooms,
            Integer area,
            String energyLabel,
            Boolean parking,
            Boolean balcony
    ) {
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
    }

    public void updateProperty(
            String title,
            String description,
            String address,
            BigDecimal rent,
            String location,
            Integer bedrooms,
            Integer area,
            String energyLabel,
            Boolean parking,
            Boolean balcony
    ) {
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
    }

    public void addImage(
            String imageUrl,
            String publicId,
            Integer displayOrder
    ) {
        PropertyImageModel image = new PropertyImageModel(
                this,
                imageUrl,
                publicId,
                displayOrder
        );

        images.add(image);
    }

    public void removeImage(PropertyImageModel image) {
        images.remove(image);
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

    public List<PropertyImageModel> getImages() {
        return List.copyOf(images);
    }
}