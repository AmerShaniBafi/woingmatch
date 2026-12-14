package nl.woningmatch.woningmatch.Property.Model;

import jakarta.persistence.*;

@Entity
@Table(name = "property_images")
public class PropertyImageModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "property_id", nullable = false)
    private PropertyModel property;

    @Column(name = "image_url", nullable = false, length = 2048)
    private String imageUrl;

    @Column(name = "public_id", nullable = false, unique = true)
    private String publicId;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    protected PropertyImageModel() {
    }

    public PropertyImageModel(
            PropertyModel property,
            String imageUrl,
            String publicId,
            Integer displayOrder
    ) {
        this.property = property;
        this.imageUrl = imageUrl;
        this.publicId = publicId;
        this.displayOrder = displayOrder;
    }

    public Long getId() {
        return id;
    }

    public PropertyModel getProperty() {
        return property;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getPublicId() {
        return publicId;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }
}