package com.apex.motors.controller.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.dto.admin.CatalogForms.*;
import com.apex.motors.service.admin.AdminCatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminCatalogController {
    private final AdminCatalogService catalog;

    public AdminCatalogController(AdminCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/brands")
    public String brands(@ModelAttribute("filter") AdminQuery query, Model model) {
        model.addAttribute("page", catalog.brands(query));
        return "admin/brands";
    }

    @GetMapping({"/brands/new", "/brands/{id}"})
    public String brand(@PathVariable(required=false) Long id, Model model) {
        if (id != null) model.addAttribute("brand", catalog.brand(id));
        return "admin/brand";
    }

    @PostMapping({"/brands", "/brands/{id}"})
    public String saveBrand(@PathVariable(required=false) Long id, @ModelAttribute BrandForm form, RedirectAttributes redirect) {
        catalog.saveBrand(id, form);
        return saved(redirect, "/admin/brands");
    }

    @PostMapping("/brands/{id}/status")
    public String brandStatus(@PathVariable long id, @RequestParam String status, RedirectAttributes redirect) {
        catalog.brandStatus(id, status);
        return saved(redirect, "/admin/brands");
    }

    @PostMapping("/brands/{id}/delete")
    public String deleteBrand(@PathVariable long id, RedirectAttributes redirect) {
        catalog.deleteBrand(id);
        return saved(redirect, "/admin/brands");
    }

    @GetMapping("/categories")
    public String categories(Model model) {
        model.addAttribute("categories", catalog.categories());
        return "admin/categories";
    }

    @PostMapping({"/categories", "/categories/{id}"})
    public String category(@PathVariable(required=false) Long id, @ModelAttribute CategoryForm form, RedirectAttributes redirect) {
        catalog.saveCategory(id, form);
        return saved(redirect, "/admin/categories");
    }

    @PostMapping("/categories/{id}/move")
    public String move(@PathVariable long id, @RequestParam long parentId, RedirectAttributes redirect) {
        catalog.move(id, parentId);
        return saved(redirect, "/admin/categories");
    }

    @PostMapping("/categories/{id}/status")
    public String categoryStatus(@PathVariable long id, @RequestParam String status, RedirectAttributes redirect) {
        catalog.categoryStatus(id, status);
        return saved(redirect, "/admin/categories");
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable long id, RedirectAttributes redirect) {
        catalog.deleteCategory(id);
        return saved(redirect, "/admin/categories");
    }

    @GetMapping("/cars")
    public String cars(@ModelAttribute("filter") AdminQuery query, Model model) {
        model.addAttribute("page", catalog.cars(query));
        model.addAttribute("catalog", catalog.catalog());
        return "admin/cars";
    }

    @GetMapping({"/cars/new", "/cars/{id}"})
    public String car(@PathVariable(required=false) Long id, Model model) {
        if (id != null) model.addAttribute("detail", catalog.car(id));
        model.addAttribute("catalog", catalog.catalog());
        return "admin/car";
    }

    @PostMapping({"/cars", "/cars/{id}"})
    public String saveCar(@PathVariable(required=false) Long id, @ModelAttribute CarForm form, RedirectAttributes redirect) {
        return saved(redirect, "/admin/cars/" + catalog.saveCar(id, form));
    }

    @PostMapping("/cars/{id}/sale")
    public String sale(@PathVariable long id, @RequestParam int version, @RequestParam String status, RedirectAttributes redirect) {
        catalog.sale(id, version, status);
        return saved(redirect, "/admin/cars/" + id);
    }

    @PostMapping({"/cars/{id}/images", "/cars/{id}/images/{imageId}"})
    public String image(@PathVariable long id, @PathVariable(required=false) Long imageId,
                        @ModelAttribute ImageForm form, RedirectAttributes redirect) {
        catalog.image(id, imageId, form);
        return saved(redirect, "/admin/cars/" + id + "#images");
    }

    @PostMapping("/cars/{id}/images/{imageId}/delete")
    public String deleteImage(@PathVariable long id, @PathVariable long imageId,
                              @RequestParam int version, RedirectAttributes redirect) {
        catalog.deleteImage(id, imageId, version);
        return saved(redirect, "/admin/cars/" + id + "#images");
    }

    @PostMapping({"/cars/{id}/specs", "/cars/{id}/specs/{specId}"})
    public String spec(@PathVariable long id, @PathVariable(required=false) Long specId,
                       @ModelAttribute SpecForm form, RedirectAttributes redirect) {
        catalog.spec(id, specId, form);
        return saved(redirect, "/admin/cars/" + id + "#specs");
    }

    @PostMapping("/cars/{id}/specs/{specId}/delete")
    public String deleteSpec(@PathVariable long id, @PathVariable long specId,
                             @RequestParam int version, RedirectAttributes redirect) {
        catalog.deleteSpec(id, specId, version);
        return saved(redirect, "/admin/cars/" + id + "#specs");
    }

    private String saved(RedirectAttributes redirect, String path) {
        redirect.addFlashAttribute("message", "操作成功");
        return "redirect:" + path;
    }
}
