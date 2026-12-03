/**
 * Mapa dos tanques: marcadores coloridos pelo status da água.
 * Clique no marcador para abrir o painel com os detalhes.
 * Camadas: Normal, Satélite e Dark.
 */
(() => {
    const mapaEl = document.getElementById("mapaTanques");
    const painel = document.getElementById("painelTanque");
    const sideNome = document.getElementById("sideNome");
    const sideConteudo = document.getElementById("sideConteudo");
    const fechar = document.getElementById("fecharPainel");
    const basemapBtns = document.querySelectorAll("[data-basemap]");

    if (!mapaEl || typeof L === "undefined") return;

    const STORAGE_KEY = "aquasense.map.basemap";
    const FUSO_BRASIL = "America/Maceio";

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

    const mapa = L.map(mapaEl, { worldCopyJump: true }).setView([-9.6658, -35.735], 7);
    const grupo = L.featureGroup().addTo(mapa);

    let camadaAtual = null;

    function setBasemap(nome) {
        const key = layers[nome] ? nome : "normal";
        if (camadaAtual) mapa.removeLayer(camadaAtual);
        camadaAtual = layers[key];
        camadaAtual.addTo(mapa);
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

    function icone(cor) {
        return L.divIcon({
            className: "pin-aqua",
            html: `<span style="
                display:block;width:18px;height:18px;border-radius:50%;
                background:${cor};border:3px solid #fff;
                box-shadow:0 2px 8px rgba(0,0,0,.35)"></span>`,
            iconSize: [18, 18],
            iconAnchor: [9, 9]
        });
    }

    function fmt(v, d = 1) {
        if (v == null || Number.isNaN(Number(v))) return "-";
        return Number(v).toFixed(d);
    }

    function abrirPainel(t) {
        sideNome.textContent = t.nome || "Tanque";
        const u = t.ultimaLeitura;
        sideConteudo.innerHTML = `
            <p><span class="pill" style="background:${t.statusCor}22;border-color:${t.statusCor}">${t.statusRotulo}</span></p>
            <p class="muted">${t.statusDescricao || ""}</p>
            <p class="muted">${u && u.dataHora ? "Última leitura: " + new Date(
                u.dataHora
            ).toLocaleString("pt-BR", { timeZone: FUSO_BRASIL }) : "Sem leitura"}</p>
            <div class="env-grid" style="margin-top:0.8rem">
                <div class="env-item"><span>Qualidade</span><strong>${t.qualidade != null ? t.qualidade + "/100" : "-"}</strong></div>
                <div class="env-item"><span>Código do sensor</span><strong>${t.codigoNo || "-"}</strong></div>
                <div class="env-item"><span>Temp. água</span><strong>${u ? fmt(u.temperaturaAgua) + " °C" : "-"}</strong></div>
                <div class="env-item"><span>pH</span><strong>${u ? fmt(u.ph, 2) : "-"}</strong></div>
                <div class="env-item"><span>TDS</span><strong>${u ? fmt(u.tds, 0) : "-"}</strong></div>
                <div class="env-item"><span>Turbidez</span><strong>${u ? fmt(u.turbidez) : "-"}</strong></div>
            </div>
            <p style="margin-top:0.9rem">${[t.endereco, t.cidade, t.estado, t.pais].filter(Boolean).join(" · ") || "Sem endereço cadastrado"}</p>
            <p class="muted">${t.piscicultorNome ? "Piscicultor: " + t.piscicultorNome : ""}</p>
            <p class="muted">${t.especie ? "Espécie: " + t.especie : ""}</p>
            <div class="form-actions" style="margin-top:1rem">
                <a class="btn-secondary" href="/tanques/editar/${t.id}">Editar tanque</a>
                <a class="btn-primary" href="/dashboard">Ver ao vivo</a>
            </div>
        `;
        painel.classList.remove("hidden");
    }

    async function carregar() {
        try {
            const res = await fetch("/api/mapa/tanques");
            if (!res.ok) return;
            const lista = await res.json();
            grupo.clearLayers();

            if (!lista.length) {
                sideNome.textContent = "Mapa";
                sideConteudo.innerHTML = "<p class='muted'>Nenhum tanque com coordenadas. Cadastre latitude e longitude e volte aqui.</p>";
                painel.classList.remove("hidden");
                return;
            }

            lista.forEach((t) => {
                const m = L.marker([t.latitude, t.longitude], { icon: icone(t.statusCor || "#8fb6c0") })
                    .bindTooltip(`${t.nome} · ${t.statusRotulo}`);
                m.on("click", async () => {
                    try {
                        const d = await fetch(`/api/mapa/tanques/${t.id}`);
                        if (d.ok) abrirPainel(await d.json());
                        else abrirPainel(t);
                    } catch (_) {
                        abrirPainel(t);
                    }
                });
                grupo.addLayer(m);
            });

            mapa.fitBounds(grupo.getBounds().pad(0.25));
        } catch (e) {
            console.warn("Falha ao carregar o mapa", e);
        }
    }

    if (fechar) {
        fechar.addEventListener("click", () => painel.classList.add("hidden"));
    }

    carregar();
    setInterval(carregar, 20000);
})();
