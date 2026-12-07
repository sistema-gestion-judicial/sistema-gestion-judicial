package mx.edu.utez.judicial.peritos.client;

import java.util.Optional;

public interface CaseFileSource {

    Optional<OficialiaCaseFile> find(String caseFileNumber);
}
