package mx.edu.utez.judicial.peritos.dao;

import java.util.List;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;

public interface ExpertDocumentDao {

    List<ExpertDocument> findByExpert(long expertId);

    long insert(ExpertDocument document);
}
