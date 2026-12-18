package ma.ensa.repertoire;

import org.springframework.data.jpa.repository.JpaRepository;
interface CampagneRepository extends JpaRepository<Campagne,Long> {
    boolean existsByAssociationIdAndArchiveFalse(Long associationId);
}
