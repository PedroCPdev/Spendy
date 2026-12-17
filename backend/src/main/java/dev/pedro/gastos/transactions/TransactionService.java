package dev.pedro.gastos.transactions;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.shared.NotFoundException;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

    private final TransactionRepository transactions;

    public TransactionService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    @Transactional(readOnly = true)
    public List<Transaction> list(UUID userId, YearMonth month) {
        return transactions.findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescCreatedAtDesc(
                userId, month.atDay(1), month.atEndOfMonth());
    }

    @Transactional
    public Transaction create(UUID userId, CreateTransactionRequest request) {
        if (request.category().type() != request.type()) {
            throw new FieldValidationException("category", "Categoria não pertence a este tipo de lançamento");
        }
        return transactions.save(new Transaction(
                userId,
                request.type(),
                request.category(),
                request.description().trim(),
                request.amount(),
                request.date()));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        // Busca pelo dono: lançamento de outro usuário responde 404, igual a um inexistente.
        var transaction = transactions
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Lançamento não encontrado"));
        transactions.delete(transaction);
    }
}
