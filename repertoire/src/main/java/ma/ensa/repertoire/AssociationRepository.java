package ma.ensa.repertoire;

import org.springframework.data.jpa.repository.JpaRepository;
interface AssociationRepository extends JpaRepository<Association,Long> {
    
}
