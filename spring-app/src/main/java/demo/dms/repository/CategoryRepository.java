package demo.dms.repository;

import demo.dms.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, String> {

    List<Category> findAllByOrderByNameAsc();

    boolean existsByParentId(String parentId);

    boolean existsByNameAndParentId(String name, String parentId);
}
