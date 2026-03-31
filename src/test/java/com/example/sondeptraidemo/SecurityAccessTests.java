package com.example.sondeptraidemo;

import com.example.sondeptraidemo.model.Category;
import com.example.sondeptraidemo.model.Product;
import com.example.sondeptraidemo.repository.CategoryRepository;
import com.example.sondeptraidemo.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAccessTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void userCanLoginAndOpenProducts() throws Exception {
        MockHttpSession session = login("user", "123456");

        mockMvc.perform(get("/products").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void userCanSearchProductsByName() throws Exception {
        MockHttpSession session = login("user", "123456");

        mockMvc.perform(get("/products").param("keyword", "lenovo").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lenovo ThinkPad T15")))
                .andExpect(content().string(not(containsString("iPhone 16 Pro Max 1TB"))));
    }

    @Test
    void userCanPaginateProducts() throws Exception {
        MockHttpSession session = login("user", "123456");

        mockMvc.perform(get("/products").param("page", "0").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Next")));

        mockMvc.perform(get("/products").param("page", "1").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Previous")));
    }

    @Test
    void userCanFilterByCategoryAndSortByPriceAscending() throws Exception {
        MockHttpSession session = login("user", "123456");
        Category phoneCategory = categoryRepository.findByNameIgnoreCase("Điện thoại").orElseThrow();

        MvcResult result = mockMvc.perform(get("/products")
                        .param("categoryId", phoneCategory.getId().toString())
                        .param("sort", "priceAsc")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Xiaomi 14T Pro")))
                .andExpect(content().string(containsString("Samsung Galaxy S24 Ultra")))
                .andExpect(content().string(containsString("iPhone 16 Pro Max 1TB")))
                .andExpect(content().string(not(containsString("Lenovo ThinkPad T15"))))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        assertThat(html.indexOf("Xiaomi 14T Pro"), greaterThan(-1));
        assertThat(html.indexOf("Samsung Galaxy S24 Ultra"), greaterThan(html.indexOf("Xiaomi 14T Pro")));
        assertThat(html.indexOf("iPhone 16 Pro Max 1TB"), greaterThan(html.indexOf("Samsung Galaxy S24 Ultra")));
    }

    @Test
    void userCanSortByPriceDescending() throws Exception {
        MockHttpSession session = login("user", "123456");

        MvcResult result = mockMvc.perform(get("/products")
                        .param("sort", "priceDesc")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("iPhone 16 Pro Max 1TB")))
                .andExpect(content().string(containsString("Asus ROG Zephyrus G14")))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        assertThat(html.indexOf("iPhone 16 Pro Max 1TB"), greaterThan(-1));
        assertThat(html.indexOf("Asus ROG Zephyrus G14"), greaterThan(html.indexOf("iPhone 16 Pro Max 1TB")));
    }

    @Test
    void adminCanOpenAddProductPage() throws Exception {
        MockHttpSession session = login("admin", "admin123");

        mockMvc.perform(get("/products/add").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void userCannotOpenAddProductPage() throws Exception {
        MockHttpSession session = login("user", "123456");

        mockMvc.perform(get("/products/add").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanOpenOrderPage() throws Exception {
        MockHttpSession session = login("user", "123456");

        mockMvc.perform(get("/order").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void userCanOpenCartPage() throws Exception {
        MockHttpSession session = login("user", "123456");

        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void adminCannotOpenCartPage() throws Exception {
        MockHttpSession session = login("admin", "admin123");

        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanAddProductToCart() throws Exception {
        MockHttpSession session = login("user", "123456");
        Product product = productRepository.findByNameIgnoreCase("Lenovo ThinkPad T15").orElseThrow();

        mockMvc.perform(post("/cart/add/{productId}", product.getId())
                        .param("quantity", "2")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));

        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lenovo ThinkPad T15")))
                .andExpect(content().string(containsString("54000")));
    }

    @Test
    void userCanCheckoutOrder() throws Exception {
        MockHttpSession session = login("user", "123456");
        Product product = productRepository.findByNameIgnoreCase("Lenovo ThinkPad T15").orElseThrow();

        mockMvc.perform(post("/cart/add/{productId}", product.getId())
                        .param("quantity", "1")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/order/checkout")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/order"))
                .andExpect(flash().attributeExists("successMessage"));

        mockMvc.perform(get("/order").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lenovo ThinkPad T15")))
                .andExpect(content().string(containsString("27000")));
    }

    @Test
    void adminCannotOpenOrderPage() throws Exception {
        MockHttpSession session = login("admin", "admin123");

        mockMvc.perform(get("/order").session(session))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(formLogin().user(username).password(password))
                .andExpect(authenticated().withUsername(username))
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
