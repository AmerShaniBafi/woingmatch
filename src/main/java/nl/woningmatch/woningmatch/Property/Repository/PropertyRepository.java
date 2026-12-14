package nl.woningmatch.woningmatch.Property.Repository;

import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PropertyRepository extends JpaRepository<PropertyModel, Long> {

}