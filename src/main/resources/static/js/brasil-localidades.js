(() => {
    const ESTADOS = [
        { sigla: "AC", nome: "Acre" },
        { sigla: "AL", nome: "Alagoas" },
        { sigla: "AP", nome: "Amapá" },
        { sigla: "AM", nome: "Amazonas" },
        { sigla: "BA", nome: "Bahia" },
        { sigla: "CE", nome: "Ceará" },
        { sigla: "DF", nome: "Distrito Federal" },
        { sigla: "ES", nome: "Espírito Santo" },
        { sigla: "GO", nome: "Goiás" },
        { sigla: "MA", nome: "Maranhão" },
        { sigla: "MT", nome: "Mato Grosso" },
        { sigla: "MS", nome: "Mato Grosso do Sul" },
        { sigla: "MG", nome: "Minas Gerais" },
        { sigla: "PA", nome: "Pará" },
        { sigla: "PB", nome: "Paraíba" },
        { sigla: "PR", nome: "Paraná" },
        { sigla: "PE", nome: "Pernambuco" },
        { sigla: "PI", nome: "Piauí" },
        { sigla: "RJ", nome: "Rio de Janeiro" },
        { sigla: "RN", nome: "Rio Grande do Norte" },
        { sigla: "RS", nome: "Rio Grande do Sul" },
        { sigla: "RO", nome: "Rondônia" },
        { sigla: "RR", nome: "Roraima" },
        { sigla: "SC", nome: "Santa Catarina" },
        { sigla: "SP", nome: "São Paulo" },
        { sigla: "SE", nome: "Sergipe" },
        { sigla: "TO", nome: "Tocantins" }
    ];

    const cacheMunicipios = new Map();

    function normalizarUf(uf) {
        if (!uf) return "";
        const t = String(uf).trim().toUpperCase();
        if (t.length === 2) return t;
        const porNome = ESTADOS.find((e) => e.nome.toUpperCase() === t);
        return porNome ? porNome.sigla : t.slice(0, 2);
    }

    function preencherEstados(select, selecionado) {
        const uf = normalizarUf(selecionado);
        select.innerHTML = "";
        const vazio = document.createElement("option");
        vazio.value = "";
        vazio.textContent = "Selecione o estado";
        select.appendChild(vazio);

        for (const e of ESTADOS) {
            const opt = document.createElement("option");
            opt.value = e.sigla;
            opt.textContent = `${e.nome} (${e.sigla})`;
            if (e.sigla === uf) opt.selected = true;
            select.appendChild(opt);
        }
    }

    async function carregarMunicipios(uf) {
        const sigla = normalizarUf(uf);
        if (!sigla) return [];
        if (cacheMunicipios.has(sigla)) return cacheMunicipios.get(sigla);

        const url = `https://servicodados.ibge.gov.br/api/v1/localidades/estados/${sigla}/municipios?orderBy=nome`;
        const res = await fetch(url);
        if (!res.ok) throw new Error("Falha ao carregar municípios");
        const data = await res.json();
        const nomes = data.map((m) => m.nome);
        cacheMunicipios.set(sigla, nomes);
        return nomes;
    }

    async function preencherMunicipios(select, uf, cidadeSelecionada) {
        select.innerHTML = "";
        const placeholder = document.createElement("option");
        placeholder.value = "";

        if (!uf) {
            placeholder.textContent = "Selecione o estado primeiro";
            select.appendChild(placeholder);
            select.disabled = true;
            return;
        }

        placeholder.textContent = "Carregando municípios…";
        select.appendChild(placeholder);
        select.disabled = true;

        try {
            const nomes = await carregarMunicipios(uf);
            select.innerHTML = "";
            const vazio = document.createElement("option");
            vazio.value = "";
            vazio.textContent = "Selecione o município";
            select.appendChild(vazio);

            const alvo = (cidadeSelecionada || "").trim().toLowerCase();
            for (const nome of nomes) {
                const opt = document.createElement("option");
                opt.value = nome;
                opt.textContent = nome;
                if (alvo && nome.toLowerCase() === alvo) opt.selected = true;
                select.appendChild(opt);
            }
            select.disabled = false;
        } catch (err) {
            select.innerHTML = "";
            const erro = document.createElement("option");
            erro.value = cidadeSelecionada || "";
            erro.textContent = cidadeSelecionada
                ? cidadeSelecionada
                : "Não foi possível carregar. Digite depois ou tente de novo.";
            if (cidadeSelecionada) erro.selected = true;
            select.appendChild(erro);
            select.disabled = false;
            console.warn(err);
        }
    }

    /**
     * Liga selects de estado/município.
     * Esperado: #estadoSelect e #cidadeSelect (ou data-brasil-estado / data-brasil-cidade).
     */
    async function init() {
        const estadoSelect =
            document.getElementById("estadoSelect") ||
            document.querySelector("[data-brasil-estado]");
        const cidadeSelect =
            document.getElementById("cidadeSelect") ||
            document.querySelector("[data-brasil-cidade]");

        if (!estadoSelect || !cidadeSelect) return;

        const ufInicial = estadoSelect.dataset.valor || estadoSelect.value || "";
        const cidadeInicial = cidadeSelect.dataset.valor || cidadeSelect.value || "";

        preencherEstados(estadoSelect, ufInicial);
        await preencherMunicipios(cidadeSelect, normalizarUf(ufInicial), cidadeInicial);

        estadoSelect.addEventListener("change", () => {
            preencherMunicipios(cidadeSelect, estadoSelect.value, "");
        });
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", init);
    } else {
        init();
    }
})();
