package dev.pedro.gastos.transactions;

import dev.pedro.gastos.categories.Category;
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
    public Transaction create(UUID userId, TransactionRequest request) {
        var category = categoryFor(userId, request.type(), request);
        return transactions.save(new Transaction(
                userId, request.type(), category, request.description().trim(), request.amount(), request.date()));
    }

    /** O tipo do lançamento não muda: a nova categoria precisa ser do tipo que ele já tem. */
    @Transactional
    public Transaction update(UUID userId, UUID id, TransactionRequest request) {
        var transaction = owned(userId, id);
        var category = categoryFor(userId, transaction.getType(), request);
        transaction.update(category, request.description().trim(), request.amount(), request.date());
        return transactions.save(transaction);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        transactions.delete(owned(userId, id));
    }

    // Busca pelo dono: lançamento de outro usuário responde 404, igual a um inexistente.
    private Transaction owned(UUID userId, UUID id) {
        return transactions
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Lançamento não encontrado"));
    }

    private Category categoryFor(UUID userId, TransactionType type, TransactionRequest request) {
        var category = categories.visible(userId, request.categoryId());
        if (category.getType() != type) {
            throw new FieldValidationException("categoryId", "Categoria não pertence a este tipo de lançamento");
        }
        return category;
    }
}
