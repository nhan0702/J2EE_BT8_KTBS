package com.example.demo.controller;

import com.example.demo.model.Product;
import com.example.demo.service.CartService;
import com.example.demo.service.ProductService;
import com.example.demo.service.CategoryService;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CartService cartService;

    @Autowired
    private org.springframework.core.io.ResourceLoader resourceLoader;

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));
    }

    @GetMapping
    public String listProducts(@RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "sort", required = false) String sort,
            Model model,
            HttpSession session) {

        Page<Product> productPage = productService.getProductsByPage(keyword, categoryId, page, 5, sort);
        List<com.example.demo.model.Category> categories = categoryService.getAllCategories();
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("keyword", keyword == null ? "" : keyword.trim());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("categories", categories);
        model.addAttribute("selectedCategoryName",
                categoryId == null ? "" : categories.stream()
                        .filter(category -> category.getId() == categoryId)
                        .map(category -> category.getName())
                        .findFirst()
                        .orElse(""));
        model.addAttribute("sort", sort == null ? "" : sort.trim());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("hasNext", productPage.hasNext());
        model.addAttribute("hasPrevious", productPage.hasPrevious());
        model.addAttribute("pageSize", 5);
        model.addAttribute("cartItemCount", cartService.getCartItemCount(session));
        model.addAttribute("isAdmin", isAdmin());

        return "product/products";
    }

    @GetMapping("/create")
    public String showCreateForm(Model model) {

        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryService.getAllCategories());

        return "product/create";
    }

    @PostMapping("/create")
    public String createProduct(@ModelAttribute Product product,
            @RequestParam("imageProduct") MultipartFile file,
            @RequestParam(value = "category", required = false) Integer categoryId) throws IOException {

        if (!file.isEmpty()) {
            // Validate file
            if (!isValidImageFile(file)) {
                return "redirect:/products/create?error=Invalid file type";
            }

            String fileName = saveUploadedFile(file);
            if (fileName != null) {
                product.setImage(fileName);
            }
        }

        if (categoryId != null) {
            product.setCategory(categoryService.getCategoryById(categoryId));
        }

        productService.saveProduct(product);

        return "redirect:/products";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model) {

        Product product = productService.getProductById(id);

        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.getAllCategories());

        return "product/edit";
    }

    @PostMapping("/update")
    public String updateProduct(@ModelAttribute Product product,
            @RequestParam("imageProduct") MultipartFile file,
            @RequestParam(value = "category", required = false) Integer categoryId) throws IOException {

        if (!file.isEmpty()) {
            // Validate file
            if (!isValidImageFile(file)) {
                return "redirect:/products/edit/" + product.getId() + "?error=Invalid file type";
            }

            String fileName = saveUploadedFile(file);
            if (fileName != null) {
                product.setImage(fileName);
            }
        }

        if (categoryId != null) {
            product.setCategory(categoryService.getCategoryById(categoryId));
        }

        productService.saveProduct(product);

        return "redirect:/products";
    }

    @GetMapping("/delete/{id}")
    public String deleteProduct(@PathVariable Integer id) {

        productService.deleteProduct(id);

        return "redirect:/products";
    }

    @PostMapping("/add-to-cart")
    public String addToCart(@RequestParam("productId") Integer productId,
            @RequestParam("quantity") Integer quantity,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "sort", required = false) String sort,
            HttpSession session) {

        Product product = productService.getProductById(productId);
        if (product != null) {
            int safeQuantity = quantity == null || quantity < 1 ? 1 : quantity;
            cartService.addToCart(session, product, safeQuantity);
        }

        String redirectUrl = UriComponentsBuilder.fromPath("/products")
                .queryParam("page", page)
                .queryParamIfPresent("keyword",
                        keyword == null || keyword.trim().isEmpty()
                                ? java.util.Optional.empty()
                                : java.util.Optional.of(keyword.trim()))
                .queryParamIfPresent("categoryId", java.util.Optional.ofNullable(categoryId))
                .queryParamIfPresent("sort",
                        sort == null || sort.trim().isEmpty()
                                ? java.util.Optional.empty()
                                : java.util.Optional.of(sort.trim()))
                .build()
                .toUriString();

        return "redirect:" + redirectUrl;
    }

    @GetMapping("/image/{filename}")
    public ResponseEntity<byte[]> getImage(@PathVariable String filename) throws IOException {
        String userHome = System.getProperty("user.home");
        String imagePath = userHome + File.separator + "Demo_Validation_Images" + File.separator + filename;
        Path path = Paths.get(imagePath);

        if (!Files.exists(path)) {
            return ResponseEntity.notFound().build();
        }

        byte[] imageBytes = Files.readAllBytes(path);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(imageBytes);
    }

    private boolean isValidImageFile(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType != null && contentType.startsWith("image/");
    }

    private String saveUploadedFile(MultipartFile file) throws IOException {
        try {
            // Use absolute path - User's home directory
            String userHome = System.getProperty("user.home");
            String uploadDir = userHome + File.separator + "Demo_Validation_Images" + File.separator;
            File uploadFolder = new File(uploadDir);

            if (!uploadFolder.exists()) {
                uploadFolder.mkdirs();
            }

            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String uniqueFilename = UUID.randomUUID().toString() + extension;

            File saveFile = new File(uploadDir + uniqueFilename);
            file.transferTo(saveFile);

            return uniqueFilename;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

}
