package com.codebattle.repository;

import com.codebattle.entity.Task;
import com.codebattle.entity.enums.Difficulty;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;

import java.util.ArrayList;
import java.util.List;

public class TaskRepositoryCustomImpl implements TaskRepositoryCustom {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<Task> searchTasks(Difficulty difficulty, String title) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Task> cq = cb.createQuery(Task.class);
        Root<Task> root = cq.from(Task.class);

        List<Predicate> predicates = new ArrayList<>();

        if (difficulty != null) {
            predicates.add(cb.equal(root.get("difficulty"), difficulty));
        }
        if (title != null && !title.isBlank()) {
            predicates.add(cb.like(
                cb.lower(root.get("title")),
                "%" + title.trim().toLowerCase() + "%"
            ));
        }

        if (!predicates.isEmpty()) {
            cq.where(predicates.toArray(new Predicate[0]));
        }
        cq.orderBy(cb.asc(root.get("createdAt")));

        return em.createQuery(cq).getResultList();
    }
}
