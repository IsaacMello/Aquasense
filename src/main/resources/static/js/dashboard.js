(() => {
    const els = {
        temp: document.getElementById("temp"),
        ph: document.getElementById("ph"),
        tds: document.getElementById("tds"),
        turbidez: document.getElementById("turbidez"),
        qualidade: document.getElementById("qualidade"),
        tempAr: document.getElementById("tempAr"),
        umidade: document.getElementById("umidade"),
        chuva: document.getElementById("chuva"),
        statusChuva: document.getElementById("statusChuva"),
        mediaHoje: document.getElementById("mediaHoje"),
        tendencia: document.getElementById("tendencia"),
        previsao: document.getElementById("previsao"),
        risco: document.getElementById("risco"),
        alertaBox: document.getElementById("alertaBox"),
        liveBadge: document.getElementById("liveBadge"),
        liveText: document.getElementById("liveText"),
        tanqueSelect: document.getElementById("tanqueSelect"),
        ultimaAtualizacao: document.getElementById("ultimaAtualizacao"),
        btnSom: document.getElementById("btnSom"),
        sound: document.getElementById("alertSound"),
        canvas: document.getElementById("graficoTemp"),
        emptyState: document.getElementById("emptyState"),
        liveContent: document.getElementById("liveContent"),
        histDe: document.getElementById("histDe"),
        histAte: document.getElementById("histAte"),
        btnBuscarHist: document.getElementById("btnBuscarHist"),
        btnVoltarLive: document.getElementById("btnVoltarLive"),
        graficoHint: document.getElementById("graficoHint"),
        graficoTitulo: document.getElementById("graficoTitulo"),
        graficoMetrica: document.getElementById("graficoMetrica"),
        modoBuscaHint: document.getElementById("modoBuscaHint")
    };

    let nodeId = null;
    let tanqueId = null;
    let somAtivo = false;
    let podeTocar = true;
    let lastSeq = null;
    let stompConnected = false;
    let stompClient = null;
    let nodeSubscription = null;
    let temTanque = false;
    let temLeituraSelecionada = false;
    let modoHistorico = false;
    let leiturasGrafico = [];
    const TIMEOUT_LORA_MS = 30 * 60 * 1000;
    const FUSO_BRASIL = "America/Maceio";
    const METRICAS_GRAFICO = {
        tds: {
            campo: "tds",
            titulo: "TDS — qualidade da água",
            legenda: "TDS (ppm)",
            cor: "#2ec4b6",
            fundo: "rgba(46, 196, 182, 0.15)"
        },
        temperaturaAgua: {
            campo: "temperaturaAgua",
            titulo: "Temperatura da água (wt)",
            legenda: "Temperatura da água (°C)",
            cor: "#38bdf8",
            fundo: "rgba(56, 189, 248, 0.15)"
        }
    };
    let metricaGrafico = "tds";

    function leituraOffline(d) {
        if (!d) return true;
        let ms = null;
        if (d.dataHora) ms = new Date(d.dataHora).getTime();
        else if (d.ts != null) {
            const t = Number(d.ts);
            ms = t > 10_000_000_000 ? t : t * 1000;
        }
        if (ms == null || Number.isNaN(ms)) return true;
        return Date.now() - ms > TIMEOUT_LORA_MS;
    }

    function atualizarBadgeConexao(d) {
        if (modoHistorico) return;
        if (leituraOffline(d)) {
            setLive(false, "Offline (+30 min)");
        } else if (stompConnected) {
            setLive(true, "Ao vivo");
        } else {
            setLive(true, "Ao vivo (banco)");
        }
    }

    const chart = new Chart(els.canvas, {
        type: "line",
        data: {
            labels: [],
            datasets: [{
                label: METRICAS_GRAFICO.tds.legenda,
                data: [],
                borderColor: METRICAS_GRAFICO.tds.cor,
                backgroundColor: METRICAS_GRAFICO.tds.fundo,
                fill: true,
                tension: 0.3,
                pointRadius: 2
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: { legend: { labels: { color: "#9fc4ce" } } },
            scales: {
                x: {
                    ticks: { color: "#9fc4ce", maxTicksLimit: 8 },
                    grid: { color: "rgba(143, 211, 225, 0.08)" }
                },
                y: {
                    ticks: { color: "#9fc4ce" },
                    grid: { color: "rgba(143, 211, 225, 0.08)" }
                }
            }
        }
    });

    function setLive(online, text) {
        els.liveBadge.classList.toggle("online", online);
        els.liveBadge.classList.toggle("offline", !online);
        els.liveText.textContent = text;
    }

    function fmt(v, digits = 1) {
        if (v === null || v === undefined || Number.isNaN(Number(v))) return "--";
        return Number(v).toFixed(digits);
    }

    function classePh(ph) {
        if (ph == null) return "";
        if (ph < 6.5 || ph > 8.5) return "critico";
        if (ph < 7 || ph > 8) return "alerta";
        return "ok";
    }

    function classeScore(score) {
        if (score == null) return "";
        if (score > 80) return "ok";
        if (score > 50) return "alerta";
        return "critico";
    }

    function qs() {
        if (tanqueId) return `?tanqueId=${encodeURIComponent(tanqueId)}`;
        if (nodeId) return `?nodeId=${encodeURIComponent(nodeId)}`;
        return "";
    }

    function toEpochSec(inputEl) {
        if (!inputEl || !inputEl.value) return null;
        const ms = Date.parse(inputEl.value + ":00-03:00");
        if (Number.isNaN(ms)) return null;
        return Math.floor(ms / 1000);
    }

    function labelPara(dataHora, detalhado) {
        if (!dataHora) return "--";
        const d = new Date(dataHora);
        return detalhado
            ? d.toLocaleString("pt-BR", {
                timeZone: FUSO_BRASIL,
                day: "2-digit",
                month: "2-digit",
                hour: "2-digit",
                minute: "2-digit"
            })
            : d.toLocaleTimeString("pt-BR", { timeZone: FUSO_BRASIL });
    }

    function limparLeituraSelecionada() {
        lastSeq = null;
        temLeituraSelecionada = false;
        leiturasGrafico = [];
        [
            els.temp, els.ph, els.tds, els.turbidez, els.qualidade,
            els.tempAr, els.umidade, els.chuva, els.statusChuva,
            els.mediaHoje, els.tendencia, els.previsao, els.risco
        ].forEach((el) => {
            if (!el) return;
            el.textContent = "--";
            el.className = el.classList.contains("metric-value") ? "metric-value" : "";
        });
        els.ultimaAtualizacao.textContent = "Sem leitura para o nó selecionado";
        els.alertaBox.classList.add("hidden");
        chart.data.labels = [];
        chart.data.datasets[0].data = [];
        chart.update("none");
    }

    function valorGrafico(leitura) {
        const campo = METRICAS_GRAFICO[metricaGrafico].campo;
        return leitura?.[campo];
    }

    function configurarMetricaGrafico() {
        const config = METRICAS_GRAFICO[metricaGrafico];
        els.graficoTitulo.textContent = config.titulo;
        chart.data.datasets[0].label = config.legenda;
        chart.data.datasets[0].borderColor = config.cor;
        chart.data.datasets[0].backgroundColor = config.fundo;
        preencherGrafico(leiturasGrafico, modoHistorico);
    }

    function mostrarVazio(semTanque) {
        if (els.emptyState) {
            els.emptyState.classList.toggle("hidden", !semTanque);
            els.emptyState.textContent = semTanque
                ? "Voce ainda nao tem tanque cadastrado. Cadastre um tanque e vincule o codigo do sensor para ver as leituras."
                : "";
        }
        if (els.liveContent) {
            els.liveContent.classList.toggle("hidden", !!semTanque);
        }
    }

    function applyReading(d, pushChart = true) {
        if (!d || !temTanque) return;
        if (!nodeId || !d.nodeId || d.nodeId !== nodeId) return;

        temLeituraSelecionada = true;
        lastSeq = d.seq ?? lastSeq;

        els.temp.textContent = fmt(d.temperaturaAgua);
        els.ph.textContent = fmt(d.ph, 2);
        els.ph.className = "metric-value " + classePh(d.ph);
        els.tds.textContent = fmt(d.tds, 0);
        els.turbidez.textContent = fmt(d.turbidez);
        els.tempAr.textContent = fmt(d.temperaturaAr) + " °C";
        els.umidade.textContent = fmt(d.umidadeAr) + " %";
        els.chuva.textContent = fmt(d.chuva, 0);
        els.statusChuva.textContent = d.chovendo ? "Chovendo" : "Seco";

        if (d.qualidade != null) atualizarQualidade(d.qualidade);

        if (d.dataHora) {
            els.ultimaAtualizacao.textContent =
                "Atualizado às " + new Date(d.dataHora).toLocaleString(
                    "pt-BR", { timeZone: FUSO_BRASIL }
                );
        }

        atualizarBadgeConexao(d);

        const valor = valorGrafico(d);
        if (pushChart && !modoHistorico && valor != null) {
            const label = labelPara(d.dataHora, false);
            chart.data.labels.push(label);
            chart.data.datasets[0].data.push(valor);
            leiturasGrafico.push(d);
            if (chart.data.labels.length > 30) {
                chart.data.labels.shift();
                chart.data.datasets[0].data.shift();
                leiturasGrafico.shift();
            }
            chart.update("none");
        }
    }

    function atualizarQualidade(score) {
        const n = Number(score);
        els.qualidade.textContent = Number.isFinite(n) ? String(n) : "--";
        els.qualidade.className = "metric-value " + classeScore(n);
        if (!Number.isFinite(n)) return;

        if (n > 80) {
            els.alertaBox.classList.add("hidden");
            podeTocar = true;
        } else if (n > 50) {
            els.alertaBox.classList.remove("hidden");
            els.alertaBox.textContent = "Qualidade da água em risco.";
            podeTocar = true;
        } else {
            els.alertaBox.classList.remove("hidden");
            els.alertaBox.textContent = "Qualidade crítica.";
            if (somAtivo && els.sound && podeTocar) {
                els.sound.play().catch(() => {});
                podeTocar = false;
            }
        }
    }

    function subscribeNode() {
        if (!stompClient || !stompConnected || !nodeId) return;
        if (nodeSubscription) {
            try { nodeSubscription.unsubscribe(); } catch (_) {}
            nodeSubscription = null;
        }
        nodeSubscription = stompClient.subscribe("/topic/node/" + nodeId, (msg) => {
            try {
                const d = JSON.parse(msg.body);
                applyReading(d, true);
                if (!modoHistorico) loadAnalise();
            } catch (_) {}
        });
    }

    async function loadTanques() {
        const res = await fetch("/api/tanques");
        if (!res.ok) {
            els.tanqueSelect.innerHTML = "<option value=\"\">Erro ao carregar</option>";
            temTanque = false;
            mostrarVazio(true);
            return;
        }
        const lista = await res.json();
        els.tanqueSelect.innerHTML = "";
        if (!lista.length) {
            els.tanqueSelect.innerHTML = "<option value=\"\">Nenhum tanque</option>";
            tanqueId = null;
            nodeId = null;
            temTanque = false;
            mostrarVazio(true);
            setLive(false, "Sem tanque");
            return;
        }
        temTanque = true;
        mostrarVazio(false);
        lista.forEach((t, i) => {
            const opt = document.createElement("option");
            opt.value = t.id;
            opt.dataset.node = t.codigoNo;
            opt.textContent = `${t.nome} (${t.codigoNo})`;
            els.tanqueSelect.appendChild(opt);
            if (i === 0) {
                tanqueId = t.id;
                nodeId = t.codigoNo;
            }
        });
        els.tanqueSelect.value = String(tanqueId);
    }

    function preencherGrafico(lista, detalhado) {
        leiturasGrafico = [...lista];
        chart.data.labels = [];
        chart.data.datasets[0].data = [];
        lista.forEach((d) => {
            const valor = valorGrafico(d);
            if (valor == null) return;
            chart.data.labels.push(labelPara(d.dataHora, detalhado));
            chart.data.datasets[0].data.push(valor);
        });
        chart.update();
    }

    async function loadHistoricoLive() {
        modoHistorico = false;
        if (els.graficoHint) els.graficoHint.textContent = "Últimas leituras do nó selecionado";
        if (els.modoBuscaHint) els.modoBuscaHint.textContent = "Deixe em branco para o gráfico ao vivo (últimas leituras)";
        chart.data.labels = [];
        chart.data.datasets[0].data = [];
        if (!temTanque || !nodeId) {
            chart.update();
            return;
        }
        const res = await fetch("/dados/historico" + qs());
        if (!res.ok) {
            setLive(false, "Falha ao consultar");
            return;
        }
        const lista = await res.json();
        preencherGrafico([...lista].reverse(), false);
        if (lista.length) {
            applyReading(lista[0], false);
        } else {
            setLive(false, "Sem leituras");
        }
    }

    async function loadHistoricoPeriodo() {
        if (!temTanque || !nodeId) return;
        const de = toEpochSec(els.histDe);
        const ate = toEpochSec(els.histAte);
        if (de == null || ate == null) {
            if (els.modoBuscaHint) {
                els.modoBuscaHint.textContent = "Informe data/hora inicial e final para buscar.";
            }
            return;
        }
        if (ate < de) {
            if (els.modoBuscaHint) {
                els.modoBuscaHint.textContent = "A data final precisa ser depois da inicial.";
            }
            return;
        }

        const base = qs();
        const sep = base.includes("?") ? "&" : "?";
        const url = "/dados/historico" + base + sep + "de=" + de + "&ate=" + ate;
        const res = await fetch(url);
        if (!res.ok) {
            if (els.modoBuscaHint) els.modoBuscaHint.textContent = "Falha ao buscar o período.";
            return;
        }
        const lista = await res.json();
        modoHistorico = true;
        setLive(false, "Histórico");
        if (els.graficoHint) {
            els.graficoHint.textContent = lista.length
                ? `${lista.length} ponto(s) no período`
                : "Nenhuma leitura neste período";
        }
        if (els.modoBuscaHint) {
            els.modoBuscaHint.textContent = "Modo histórico — use “Ao vivo” para voltar.";
        }
        preencherGrafico(lista, true);
        if (lista.length) applyReading(lista[lista.length - 1], false);
    }

    async function loadAnalise() {
        if (!temTanque || !nodeId || !temLeituraSelecionada || modoHistorico) return;
        const [mediaRes, tendRes, prevRes, riscoRes] = await Promise.all([
            fetch("/dados/media-hoje" + qs()),
            fetch("/dados/tendencia" + qs()),
            fetch("/dados/previsao" + qs()),
            fetch("/dados/previsao-risco" + qs())
        ]);
        if (mediaRes.ok) {
            const m = await mediaRes.json();
            els.mediaHoje.textContent = fmt(m.media) + " °C";
        }
        if (tendRes.ok) {
            const t = await tendRes.json();
            els.tendencia.textContent = t.tendencia || "--";
        }
        if (prevRes.ok) {
            const p = await prevRes.json();
            els.previsao.textContent = fmt(p.previsao) + " °C";
        }
        if (riscoRes.ok) {
            const r = await riscoRes.json();
            els.risco.textContent = r.risco || "--";
            els.risco.className = (r.risco || "").includes("CRÍTICO") ? "critico" : "";
        }
    }

    async function pollUltima() {
        if (!temTanque || !nodeId || modoHistorico) return;
        try {
            const res = await fetch("/dados/ultima" + qs());
            if (res.status === 204 || !res.ok) return;
            const d = await res.json();
            if (d.seq != null && d.seq !== lastSeq) {
                applyReading(d, true);
                loadAnalise();
            } else if (lastSeq == null) {
                applyReading(d, false);
            } else {
                atualizarBadgeConexao(d);
            }
        } catch (_) {
            if (!stompConnected) setLive(false, "Sem conexão");
        }
    }

    function connectWs() {
        const socket = new SockJS("/ws");
        stompClient = Stomp.over(socket);
        stompClient.debug = null;
        stompClient.connect({}, () => {
            stompConnected = true;
            subscribeNode();
            if (!modoHistorico) pollUltima();
        }, () => {
            stompConnected = false;
            if (!modoHistorico) setLive(false, "Reconectando…");
            setTimeout(connectWs, 4000);
        });
    }

    if (els.btnSom) {
        els.btnSom.addEventListener("click", () => {
            somAtivo = !somAtivo;
            els.btnSom.setAttribute("aria-pressed", String(somAtivo));
            els.btnSom.textContent = somAtivo ? "Som ativo" : "Som de alerta";
            if (somAtivo && els.sound) {
                els.sound.play().then(() => {
                    els.sound.pause();
                    els.sound.currentTime = 0;
                }).catch(() => {});
            }
        });
    }

    if (els.btnBuscarHist) {
        els.btnBuscarHist.addEventListener("click", () => loadHistoricoPeriodo());
    }
    if (els.btnVoltarLive) {
        els.btnVoltarLive.addEventListener("click", async () => {
            await loadHistoricoLive();
            await loadAnalise();
            await pollUltima();
        });
    }

    if (els.graficoMetrica) {
        els.graficoMetrica.addEventListener("change", () => {
            metricaGrafico = METRICAS_GRAFICO[els.graficoMetrica.value]
                ? els.graficoMetrica.value
                : "tds";
            configurarMetricaGrafico();
        });
    }

    els.tanqueSelect.addEventListener("change", async () => {
        const opt = els.tanqueSelect.selectedOptions[0];
        tanqueId = opt?.value ? Number(opt.value) : null;
        nodeId = opt?.dataset.node || null;
        limparLeituraSelecionada();
        setLive(false, "Verificando…");
        subscribeNode();
        if (modoHistorico && els.histDe?.value && els.histAte?.value) {
            await loadHistoricoPeriodo();
        } else {
            await loadHistoricoLive();
            await loadAnalise();
            await pollUltima();
        }
    });

    async function boot() {
        setLive(false, "Conectando…");
        await loadTanques();
        if (!temTanque) return;
        await loadHistoricoLive();
        await loadAnalise();
        await pollUltima();
        connectWs();
        setInterval(pollUltima, 3000);
    }

    boot();
})();
