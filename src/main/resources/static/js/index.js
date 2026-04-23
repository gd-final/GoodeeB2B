document.addEventListener('DOMContentLoaded', function () {

    var indexAlertMessageEl = document.getElementById('indexAlertMessage');
    var indexAlertMessage = indexAlertMessageEl ? indexAlertMessageEl.value : '';
    if (indexAlertMessage) {
        alert(indexAlertMessage);
    }
    var track = document.getElementById('carouselTrack');
    if (!track) return;

    var originalSlides = Array.prototype.slice.call(track.querySelectorAll('.main-carousel__slide'));
    if (originalSlides.length === 0) return;

    var viewport = track.parentElement;
    var prevBtn = document.getElementById('carouselPrevBtn');
    var nextBtn = document.getElementById('carouselNextBtn');
    var toggleBtn = document.getElementById('carouselToggleBtn');
    var toggleIconEl = toggleBtn ? toggleBtn.querySelector('i') : null;
    var toggleTextEl = toggleBtn ? toggleBtn.querySelector('.main-carousel__toggle-text') : null;
    var currentPageEl = document.getElementById('carouselCurrentPage');
    var totalPagesEl = document.getElementById('carouselTotalPages');
    var indicatorEl = document.getElementById('carouselIndicator');

    var SLIDES_PER_VIEW = 2;
    var AUTO_PLAY_DELAY = 4000;

    var pages = buildPages(originalSlides, SLIDES_PER_VIEW);
    var totalPages = pages.length;
    var currentPage = 0;
    var renderIndex = totalPages > 1 ? 1 : 0;
    var timer = null;
    var playing = true;
    var isAnimating = false;

    if (totalPages === 0) return;

    buildInfiniteTrack();
    buildIndicators();

    totalPagesEl.textContent = totalPages;

    function buildPages(slides, pageSize) {
        var groupedPages = [];

        for (var i = 0; i < slides.length; i += pageSize) {
            var pageEl = document.createElement('div');
            pageEl.className = 'main-carousel__page-item';

            for (var j = 0; j < pageSize; j++) {
                var slide = slides[i + j];
                if (slide) {
                    pageEl.appendChild(slide);
                    continue;
                }

                var emptySlide = document.createElement('div');
                emptySlide.className = 'main-carousel__slide main-carousel__slide--empty';
                emptySlide.setAttribute('aria-hidden', 'true');
                pageEl.appendChild(emptySlide);
            }

            groupedPages.push(pageEl);
        }

        return groupedPages;
    }

    function buildInfiniteTrack() {
        track.innerHTML = '';

        if (totalPages > 1) {
            track.appendChild(pages[totalPages - 1].cloneNode(true));
        }

        for (var i = 0; i < pages.length; i++) {
            track.appendChild(pages[i]);
        }

        if (totalPages > 1) {
            track.appendChild(pages[0].cloneNode(true));
        }
    }

    function buildIndicators() {
        if (!indicatorEl) return;

        indicatorEl.innerHTML = '';

        for (var i = 0; i < totalPages; i++) {
            var bar = document.createElement('button');
            bar.type = 'button';
            bar.className = 'main-carousel__indicator-bar' + (i === 0 ? ' is-active' : '');
            bar.setAttribute('role', 'tab');
            bar.setAttribute('aria-label', (i + 1) + '번째 슬라이드 그룹');
            bar.setAttribute('aria-selected', i === 0 ? 'true' : 'false');
            bar.dataset.page = i;
            indicatorEl.appendChild(bar);
        }
    }

    function updateIndicators() {
        if (!indicatorEl) return;

        var bars = indicatorEl.querySelectorAll('.main-carousel__indicator-bar');
        for (var i = 0; i < bars.length; i++) {
            var isActive = i === currentPage;
            bars[i].classList.toggle('is-active', isActive);
            bars[i].setAttribute('aria-selected', isActive ? 'true' : 'false');
        }
    }

    function getPageWidth() {
        return viewport.getBoundingClientRect().width;
    }

    function setTransition(enabled) {
        track.style.transition = enabled ? 'transform 0.5s ease' : 'none';
    }

    function syncUi() {
        currentPageEl.textContent = currentPage + 1;
        updateIndicators();
    }

    function applyTransform(animate) {
        setTransition(animate);
        track.style.transform = 'translateX(-' + (getPageWidth() * renderIndex) + 'px)';
    }

    function moveTo(targetRenderIndex, targetPage, animate) {
        if (isAnimating && animate) return;

        renderIndex = targetRenderIndex;
        currentPage = targetPage;
        syncUi();
        applyTransform(animate);
        isAnimating = animate;
    }

    function normalizeAfterLoop() {
        if (totalPages <= 1) {
            isAnimating = false;
            return;
        }

        if (renderIndex === totalPages + 1) {
            renderIndex = 1;
        } else if (renderIndex === 0) {
            renderIndex = totalPages;
        } else {
            isAnimating = false;
            return;
        }

        setTransition(false);
        track.style.transform = 'translateX(-' + (getPageWidth() * renderIndex) + 'px)';
        track.offsetHeight;
        setTransition(true);
        isAnimating = false;
    }

    function goNext() {
        if (totalPages <= 1) return;
        moveTo(renderIndex + 1, (currentPage + 1) % totalPages, true);
    }

    function goPrev() {
        if (totalPages <= 1) return;
        moveTo(renderIndex - 1, (currentPage - 1 + totalPages) % totalPages, true);
    }

    function updateToggleButton() {
        if (!toggleBtn || !toggleIconEl || !toggleTextEl) return;

        if (playing) {
            toggleIconEl.className = 'fas fa-pause';
            toggleTextEl.textContent = '멈춤';
            toggleBtn.setAttribute('aria-label', '자동 재생 멈춤');
            return;
        }

        toggleIconEl.className = 'fas fa-play';
        toggleTextEl.textContent = '재생';
        toggleBtn.setAttribute('aria-label', '자동 재생 시작');
    }

    function startAutoPlay() {
        if (totalPages <= 1 || !toggleBtn) return;

        if (timer) clearInterval(timer);
        timer = setInterval(function () {
            if (!isAnimating) goNext();
        }, AUTO_PLAY_DELAY);
        playing = true;
        updateToggleButton();
    }

    function stopAutoPlay() {
        if (timer) {
            clearInterval(timer);
            timer = null;
        }

        playing = false;
        updateToggleButton();
    }

    if (indicatorEl) {
        indicatorEl.addEventListener('click', function (e) {
            var bar = e.target.closest('.main-carousel__indicator-bar');
            if (!bar || isAnimating) return;

            var targetPage = parseInt(bar.dataset.page, 10);
            moveTo(targetPage + 1, targetPage, true);

            if (playing) startAutoPlay();
        });
    }

    if (prevBtn) {
        prevBtn.addEventListener('click', function () {
            if (isAnimating) return;
            goPrev();
            if (playing) startAutoPlay();
        });
    }

    if (nextBtn) {
        nextBtn.addEventListener('click', function () {
            if (isAnimating) return;
            goNext();
            if (playing) startAutoPlay();
        });
    }

    if (toggleBtn) {
        toggleBtn.addEventListener('click', function () {
            if (playing) {
                stopAutoPlay();
            } else {
                startAutoPlay();
            }
        });
    }

    track.addEventListener('transitionend', normalizeAfterLoop);

    window.addEventListener('resize', function () {
        setTransition(false);
        track.style.transform = 'translateX(-' + (getPageWidth() * renderIndex) + 'px)';
        track.offsetHeight;
        setTransition(true);
    });

    syncUi();
    applyTransform(false);
    updateToggleButton();
    startAutoPlay();

    var homeProductCarouselRoot = document.querySelector('.main-product-carousel--home');
    var homeMonthlyPopularCarouselRoot = document.querySelector('.main-product-carousel--monthly');
    var homeBestProductCarouselRoot = document.querySelector('.main-product-carousel--best');
    var homeProductCarousel = createProductCarousel(homeProductCarouselRoot);

    createProductCarousel(homeMonthlyPopularCarouselRoot);
    createProductCarousel(homeBestProductCarouselRoot);
    initHomeProductFilterButtons(homeProductCarouselRoot, homeProductCarousel);

    function initHomeProductFilterButtons(carouselRoot, homeProductCarousel) {
        var filterButtons = carouselRoot
            ? Array.prototype.slice.call(carouselRoot.querySelectorAll('.main-product-carousel__filter-btn'))
            : [];

        if (!homeProductCarousel || !carouselRoot || filterButtons.length === 0) return;

        var apiUrl = carouselRoot.dataset.apiUrl || '';
        var homeProductCache = new Map();
        var requestSequence = 0;

        function setActiveButton(targetButton) {
            filterButtons.forEach(function (item) {
                var isActive = item === targetButton;
                item.classList.toggle('is-active', isActive);
                item.setAttribute('aria-pressed', isActive ? 'true' : 'false');
            });
        }

        filterButtons.forEach(function (button) {
            button.addEventListener('click', function () {
                var categoryCode = button.dataset.categoryCode || '';

                setActiveButton(button);

                if (!apiUrl) return;

                if (homeProductCache.has(categoryCode)) {
                    homeProductCarousel.setProducts(homeProductCache.get(categoryCode), categoryCode);
                    return;
                }

                var requestUrl = categoryCode
                    ? apiUrl + '?categoryCode=' + encodeURIComponent(categoryCode)
                    : apiUrl;
                var currentRequestId = ++requestSequence;

                fetch(requestUrl, {
                    headers: {
                        'X-Requested-With': 'XMLHttpRequest'
                    }
                })
                    .then(function (response) {
                        if (!response.ok) {
                            throw new Error('Failed to fetch home products');
                        }

                        return response.json();
                    })
                    .then(function (products) {
                        if (currentRequestId !== requestSequence) return;

                        var safeProducts = Array.isArray(products) ? products : [];
                        homeProductCache.set(categoryCode, safeProducts);
                        homeProductCarousel.setProducts(safeProducts, categoryCode);
                    })
                    .catch(function (error) {
                        if (currentRequestId !== requestSequence) return;
                        console.error(error);
                    });
            });
        });
    }

    function createProductCarousel(carouselRoot) {
        var productTrack = carouselRoot ? carouselRoot.querySelector('[data-role="product-track"]') : null;
        var prevProductBtn = carouselRoot ? carouselRoot.querySelector('[data-role="product-prev"]') : null;
        var nextProductBtn = carouselRoot ? carouselRoot.querySelector('[data-role="product-next"]') : null;

        if (!carouselRoot || !productTrack) return null;

        var state = {
            productIndex: 0,
            productVisible: 5,
            resizeTimer: null,
            touchStartX: 0,
            currentCategory: '',
            discountRate: Number(carouselRoot.dataset.discountRate || 0) || 0
        };

        function getProductCards() {
            return Array.prototype.slice.call(
                productTrack.querySelectorAll('.main-product-card:not(.main-product-card--empty)')
            );
        }

        function getProductGap() {
            var styles = window.getComputedStyle(productTrack);
            return parseFloat(styles.gap || styles.columnGap || '0') || 0;
        }

        function slideProducts() {
            var productCards = getProductCards();

            if (productCards.length <= state.productVisible) {
                productTrack.style.transform = 'translateX(0)';
                return;
            }

            var cardWidth = productCards[0].getBoundingClientRect().width + getProductGap();
            productTrack.style.transform = 'translateX(-' + (state.productIndex * cardWidth) + 'px)';
        }

        function renderProductNav() {
            var productCards = getProductCards();
            var maxIndex = Math.max(0, productCards.length - state.productVisible);
            var disableNav = productCards.length <= state.productVisible;

            productTrack.classList.toggle('is-centered', disableNav);

            if (prevProductBtn) {
                prevProductBtn.disabled = disableNav || state.productIndex === 0;
            }

            if (nextProductBtn) {
                nextProductBtn.disabled = disableNav || state.productIndex >= maxIndex;
            }
        }

        function updateVisibleProducts() {
            var width = window.innerWidth;
            var productCards = getProductCards();

            state.productVisible = width <= 480 ? 1 : width <= 768 ? 2 : width <= 1180 ? 3 : 5;

            var maxIndex = Math.max(0, productCards.length - state.productVisible);
            if (state.productIndex > maxIndex) {
                state.productIndex = maxIndex;
            }

            slideProducts();
            renderProductNav();
        }

        function escapeHtml(value) {
            return String(value || '')
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;')
                .replace(/'/g, '&#39;');
        }

        function formatPrice(price) {
            return '₩' + Number(price || 0).toLocaleString('ko-KR');
        }

        function resolveUploadPath(filePath) {
            var path = String(filePath || '').trim();
            if (!path) return '';
            if (/^https?:\/\//i.test(path)) return path;
            if (path.startsWith('/upload/')) return path;
            return path.startsWith('/') ? '/upload' + path : '/upload/' + path;
        }

        function getSalePrice(price) {
            return Math.round(Number(price || 0) * (1 - state.discountRate / 100));
        }

        function buildRankBadge(rank) {
            if (rank === 1) {
                return '<span class="main-product-card__rank main-product-card__rank--gold">' +
                    '<i class="fas fa-crown" aria-hidden="true"></i>' +
                    '<span>BEST 1</span>' +
                    '</span>';
            }

            if (rank === 2) {
                return '<span class="main-product-card__rank main-product-card__rank--silver">2</span>';
            }

            if (rank === 3) {
                return '<span class="main-product-card__rank main-product-card__rank--bronze">3</span>';
            }

            return '<span class="main-product-card__rank main-product-card__rank--basic">' + rank + '</span>';
        }

        function buildProductCard(product, index) {
            var productId = Number(product && product.id ? product.id : 0);
            var productLink = '/products/' + productId;
            var displayName = escapeHtml(product && product.displayName ? product.displayName : '상품');
            var categoryName = escapeHtml(product && product.categoryName ? product.categoryName : '카테고리');
            var mainImg = resolveUploadPath(product && product.mainImg);
            var price = Number(product && product.price ? product.price : 0);
            var rank = index + 1;

            var imageMarkup = mainImg
                ? '<img src="' + escapeHtml(mainImg) + '" alt="' + displayName + '">'
                : '<div class="main-product-card__thumb"><i class="fas fa-box" aria-hidden="true"></i></div>';

            var discountLabel = '회원할인가' + (state.discountRate > 0 ? ' ' + state.discountRate + '%' : '');

            return '<li class="main-product-card">' +
                '<a href="' + productLink + '" class="main-product-card__img-wrap" aria-label="' + displayName + '">' +
                buildRankBadge(rank) +
                imageMarkup +
                '</a>' +
                '<div class="main-product-card__body">' +
                '<span class="main-product-card__cat">' + categoryName + '</span>' +
                '<h3 class="main-product-card__name"><a href="' + productLink + '">' + displayName + '</a></h3>' +
                '<div class="main-product-card__price-box">' +
                '<p class="main-product-card__price-original">' + formatPrice(price) + '</p>' +
                '<p class="main-product-card__price-sale">' +
                '<span class="main-product-card__price-label">' + discountLabel + '</span>' +
                '<strong>' + formatPrice(getSalePrice(price)) + '</strong>' +
                '</p>' +
                '</div>' +
                '</div>' +
                '</li>';
        }

        function buildEmptyCard() {
            return '<li class="main-product-card main-product-card--empty">' +
                '<div class="main-product-card__empty-text">추천 상품이 아직 준비되지 않았습니다.</div>' +
                '</li>';
        }

        function renderProducts(products, categoryCode) {
            var safeProducts = Array.isArray(products) ? products : [];

            state.currentCategory = categoryCode || '';
            state.productIndex = 0;
            productTrack.innerHTML = safeProducts.length
                ? safeProducts.map(function (product, index) {
                    return buildProductCard(product, index);
                }).join('')
                : buildEmptyCard();

            updateVisibleProducts();
        }

        prevProductBtn?.addEventListener('click', function () {
            if (state.productIndex <= 0) return;
            state.productIndex -= 1;
            slideProducts();
            renderProductNav();
        });

        nextProductBtn?.addEventListener('click', function () {
            var productCards = getProductCards();
            if (state.productIndex >= productCards.length - state.productVisible) return;

            state.productIndex += 1;
            slideProducts();
            renderProductNav();
        });

        productTrack.addEventListener('touchstart', function (e) {
            state.touchStartX = e.touches[0].clientX;
        }, { passive: true });

        productTrack.addEventListener('touchend', function (e) {
            var diff = state.touchStartX - e.changedTouches[0].clientX;
            if (Math.abs(diff) < 40) return;

            if (diff > 0) {
                nextProductBtn?.click();
            } else {
                prevProductBtn?.click();
            }
        });

        window.addEventListener('resize', function () {
            clearTimeout(state.resizeTimer);
            state.resizeTimer = setTimeout(updateVisibleProducts, 200);
        });

        updateVisibleProducts();

        return {
            setProducts: renderProducts,
            getCurrentCategory: function () {
                return state.currentCategory;
            }
        };
    }
});
