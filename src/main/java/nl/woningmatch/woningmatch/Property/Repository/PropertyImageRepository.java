package nl.woningmatch.woningmatch.Property.Repository;

import nl.woningmatch.woningmatch.Property.Model.PropertyImageModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PropertyImageRepository extends JpaRepository<PropertyImageModel, Long> {

    Optional<PropertyImageModel> findByIdAndPropertyId(
            Long id,
            Long propertyId
    );
}