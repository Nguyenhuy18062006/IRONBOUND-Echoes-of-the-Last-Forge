package gearsmith.server;

import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class RunService {
    private final RunRepository repository;

    RunService(RunRepository repository) {
        this.repository = repository;
    }

    boolean save(RunResult result) {
        if (!result.valid()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid run result");
        }
        try {
            repository.insert(result);
            return true;
        } catch (DuplicateKeyException duplicate) {
            if (repository.find(result.id()).filter(result::equals).isPresent()) {
                return false;
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Run ID already exists", duplicate);
        }
    }

    List<RunResult> best() {
        return repository.best();
    }
}
