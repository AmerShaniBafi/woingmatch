package nl.woningmatch.woningmatch.Property.Dto;

public class PropertyImageResponse {

    private final Long id;
    private final String imageUrl;
    private final Integer displayOrder;

    public PropertyImageResponse(
            Long id,
            String imageUrl,
            Integer displayOrder
    ) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.displayOrder = displayOrder;
    }

    public Long getId() {
        return id;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }
}