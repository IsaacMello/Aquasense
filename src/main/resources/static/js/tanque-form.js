/**
 * Mapa do formulário de tanque.
 * Clique ou arraste o marcador para preencher latitude e longitude.
 * Camadas: Normal, Satélite e Dark.
 */
(() => {
    const el = document.getElementById("pickerMap");
    const latInput = document.getElementById("latInput");
    const lngInput = document.getElementById("lngInput");
    const basemapBtns = document.querySelectorAll("[data-basemap]");
    if (!el || typeof L === "undefined") return;

    const STORAGE_KEY = "aquasense.map.basemap";

    const lat0 = parseFloat(latInput?.value) || -9.6658;
    const lng0 = parseFloat(lngInput?.value) || -35.735;

    const layers = {
        normal: L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
            maxZoom: 19,
            attribution: "&copy; OpenStreetMap"
        }),
        satelite: L.tileLayer(
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
            {
                maxZoom: 19,
                attribution: "Tiles &copy; Esri"
            }
        ),
        dark: L.tileLayer("https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png", {
            maxZoom: 20,
            attribution: "&copy; OpenStreetMap &copy; CARTO"
        })
    };

    const map = L.map(el).setView([lat0, lng0], 11);
    let camadaAtual = null;

    function setBasemap(nome) {
        const key = layers[nome] ? nome : "normal";
        if (camadaAtual) map.removeLayer(camadaAtual);
        camadaAtual = layers[key];
        camadaAtual.addTo(map);
        try { localStorage.setItem(STORAGE_KEY, key); } catch (_) { /* ignore */ }

        basemapBtns.forEach((btn) => {
            const ativo = btn.getAttribute("data-basemap") === key;
            btn.classList.toggle("active", ativo);
            btn.setAttribute("aria-pressed", ativo ? "true" : "false");
        });
    }

    const salvo = (() => {
        try { return localStorage.getItem(STORAGE_KEY); } catch (_) { return null; }
    })();
    setBasemap(salvo || "normal");

    basemapBtns.forEach((btn) => {
        btn.addEventListener("click", () => setBasemap(btn.getAttribute("data-basemap")));
    });

    let marker = L.marker([lat0, lng0], { draggable: true }).addTo(map);

    function syncInputs(latlng) {
        if (latInput) latInput.value = latlng.lat.toFixed(6);
        if (lngInput) lngInput.value = latlng.lng.toFixed(6);
    }

    marker.on("dragend", () => syncInputs(marker.getLatLng()));

    map.on("click", (e) => {
        marker.setLatLng(e.latlng);
        syncInputs(e.latlng);
    });

    function fromInputs() {
        const lat = parseFloat(latInput.value);
        const lng = parseFloat(lngInput.value);
        if (Number.isFinite(lat) && Number.isFinite(lng)) {
            marker.setLatLng([lat, lng]);
            map.panTo([lat, lng]);
        }
    }
    latInput?.addEventListener("change", fromInputs);
    lngInput?.addEventListener("change", fromInputs);
})();
