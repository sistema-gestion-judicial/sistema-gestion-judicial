package mx.edu.utez.judicial.peritos.dao;

import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.peritos.model.Expert;

public interface ExpertDao {

    List<Expert> findAll();

    Optional<Expert> findById(long id);

    long insert(Expert expert);

    void update(Expert expert);

    void changeStatus(long id, boolean active, String reason);
}
