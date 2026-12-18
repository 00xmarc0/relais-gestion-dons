package ma.ensa.repertoire;

import org.springframework.data.jpa.repository.JpaRepository;
interface DonateurRepository extends JpaRepository<Donateur,Long> {
    
}
