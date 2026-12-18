package dev.pedro.gastos.transactions;

import dev.pedro.gastos.categories.CategoryService;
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
    private final CategoryService categories;

    public TransactionService(TransactionRepository transactions, CategoryService categories) {
        this.transactions = transactions;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<Transaction> list(UUID userId, YearMonth month) {
        return transactions.findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescCreatedAtDesc(
                userId, month.atDay(1), month.atEndOfMonth());
    }

    @Transactional
    public Transaction create(UUID userId, CreateTransactionRequest request) {
        var category = categories.visible(userId, request.categoryId());
        if (category.getType() != request.type()) {
            throw new FieldValidationException("categoryId", "Categoria não pertence a este tipo de lançamento");
        }
        return transactions.save(new Transaction(
                userId, request.type(), category, request.description().trim(), request.amount(), request.date()));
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
