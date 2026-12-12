document.addEventListener("DOMContentLoaded", function () {
    // 1. Cập nhật năm footer
    const yearSpan = document.getElementById("current-year");
    if (yearSpan) yearSpan.textContent = new Date().getFullYear();

    // 2. Mobile Menu (Storefront)
    const mobileMenuButton = document.getElementById("mobile-menu-button");
    const mobileMenu = document.getElementById("mobile-menu");
    if (mobileMenuButton && mobileMenu) {
        mobileMenuButton.addEventListener("click", () => mobileMenu.classList.toggle("hidden"));
    }

    // 3. Mobile Categories Accordion
    const mobileCategoriesButton = document.getElementById("mobile-categories-button");
    const mobileCategoriesDropdown = document.getElementById("mobile-categories-dropdown");
    if (mobileCategoriesButton && mobileCategoriesDropdown) {
        mobileCategoriesButton.addEventListener("click", () => {
            mobileCategoriesDropdown.classList.toggle("hidden");
        });
    }

    // 4. Admin Mobile Sidebar Drawer
    const adminSidebarToggle = document.getElementById("admin-sidebar-toggle");
    const adminSidebar = document.getElementById("admin-sidebar");
    const adminSidebarOverlay = document.getElementById("admin-sidebar-overlay");
    if (adminSidebarToggle && adminSidebar) {
        const toggleSidebar = () => {
            adminSidebar.classList.toggle("-translate-x-full");
            if (adminSidebarOverlay) {
                adminSidebarOverlay.classList.toggle("hidden");
            }
        };
        adminSidebarToggle.addEventListener("click", toggleSidebar);
        if (adminSidebarOverlay) {
            adminSidebarOverlay.addEventListener("click", toggleSidebar);
        }
    }

    // 5. AJAX Add-to-Cart với Progressive Enhancement & CSRF
    const csrfTokenMeta = document.querySelector('meta[name="_csrf"]');
    const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');

    document.querySelectorAll(".js-add-to-cart-form").forEach((form) => {
        form.addEventListener("submit", async function (e) {
            e.preventDefault();
            const submitBtn = form.querySelector('button[type="submit"]');
            if (submitBtn) submitBtn.disabled = true;

            try {
                const headers = {
                    "X-Requested-With": "XMLHttpRequest",
                    "Accept": "application/json"
                };
                if (csrfTokenMeta && csrfHeaderMeta) {
                    headers[csrfHeaderMeta.content] = csrfTokenMeta.content;
                }

                const response = await fetch(form.action, {
                    method: "POST",
                    headers: headers,
                    credentials: "same-origin"
                });

                if (!response.ok) {
                    showToast("Không thể thêm sản phẩm vào giỏ hàng.", true);
                    return;
                }

                const data = await response.json();
                if (typeof data.cartCount === "number") {
                    updateCartBadges(data.cartCount);
                }
                showToast(data.message || "Đã thêm vào giỏ hàng!", false);
            } catch (err) {
                // Fallback to regular form submit if fetch fails
                form.submit();
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });
    });

    function updateCartBadges(count) {
        document.querySelectorAll(".js-cart-badge").forEach((badge) => {
            badge.textContent = count;
            badge.classList.toggle("hidden", count <= 0);
        });
    }

    let toastTimer = null;
    function showToast(message, isError) {
        let toast = document.getElementById("cart-toast");
        if (!toast) {
            toast = document.createElement("div");
            toast.id = "cart-toast";
            toast.className = "toast-banner";
            document.body.appendChild(toast);
        }
        toast.innerHTML = isError
            ? '<i class="fas fa-exclamation-circle text-red-400"></i><span></span>'
            : '<i class="fas fa-check-circle text-pink-400"></i><span></span>';
        toast.querySelector("span").textContent = message;
        toast.classList.add("show");

        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => toast.classList.remove("show"), 2500);
    }

    // 6. Hiệu ứng hoa rơi khi click chuột
    document.addEventListener("click", function (e) {
        if (e.target.closest("a, button, input, select, textarea, form")) return;

        for (let i = 0; i < 5; i++) {
            setTimeout(() => createPetal(e.clientX, e.clientY), i * 50);
        }
    });

    function createPetal(x, y) {
        const petal = document.createElement("span");
        const petals = ["🌸", "💮", "🌹", "🌺"];
        petal.textContent = petals[Math.floor(Math.random() * petals.length)];
        petal.classList.add("petal");

        const size = 1 + Math.random();
        const duration = 2 + Math.random() * 2;

        petal.style.fontSize = `${size}rem`;
        petal.style.setProperty("--fall-duration", `${duration}s`);

        const offsetX = (Math.random() - 0.5) * 50;
        const offsetY = (Math.random() - 0.5) * 50;

        petal.style.left = `${x + offsetX}px`;
        petal.style.top = `${y + offsetY}px`;

        document.body.appendChild(petal);
        petal.addEventListener("animationend", () => petal.remove());
    }
});
