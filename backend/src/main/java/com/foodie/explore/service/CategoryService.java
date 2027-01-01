package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.foodie.explore.common.BizException;
import com.foodie.explore.dto.CategoryDTO;
import com.foodie.explore.entity.Category;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.mapper.CategoryMapper;
import com.foodie.explore.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final ShopMapper shopMapper;

    public List<Category> list(boolean onlyEnabled) {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(onlyEnabled, Category::getStatus, 1)
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));
    }

    public Category save(CategoryDTO dto) {
        Long duplicated = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getName, dto.getName())
                .ne(dto.getId() != null, Category::getId, dto.getId()));
        if (duplicated != null && duplicated > 0) {
            throw new BizException("分类名称已存在");
        }
        Category category = new Category();
        category.setId(dto.getId());
        category.setName(dto.getName());
        category.setIcon(dto.getIcon());
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        category.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        if (dto.getId() == null) {
            categoryMapper.insert(category);
        } else {
            categoryMapper.updateById(category);
        }
        return categoryMapper.selectById(category.getId());
    }

    public void delete(Long id) {
        Long used = shopMapper.selectCount(new LambdaQueryWrapper<Shop>().eq(Shop::getCategoryId, id));
        if (used != null && used > 0) {
            throw new BizException("该分类下还有店铺，无法删除");
        }
        categoryMapper.deleteById(id);
    }
}