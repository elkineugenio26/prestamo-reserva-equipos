package edu.unit5.labloans.application.fakes;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.RequestFilter;
import edu.unit5.labloans.ports.out.LoanRequestRepository;

/** Fake en memoria: los datos viven solo durante el test. NO prueba persistencia PostgreSQL. */
public class InMemoryLoanRequestRepository implements LoanRequestRepository {

    private final Map<Long, LoanRequest> data = new TreeMap<>();
    private long sequence = 0;

    @Override
    public LoanRequest save(LoanRequest request) {
        LoanRequest stored = request.id() == null ? request.withId(++sequence) : request;
        data.put(stored.id(), stored);
        return stored;
    }

    @Override
    public Optional<LoanRequest> findById(long id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<LoanRequest> findByUnitId(long unitId) {
        return data.values().stream().filter(r -> r.unitId() == unitId).toList();
    }

    @Override
    public List<LoanRequest> findByRequester(String requester) {
        return data.values().stream().filter(r -> r.requester().equals(requester)).toList();
    }

    @Override
    public List<LoanRequest> search(RequestFilter filter) {
        return data.values().stream().filter(filter::matches).toList();
    }
}
