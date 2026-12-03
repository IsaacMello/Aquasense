(() => {
    const tbody = document.querySelector("#tabela tbody");
    const filtroAno = document.getElementById("filtroAno");
    const filtroMes = document.getElementById("filtroMes");
    const filtroTipo = document.getElementById("filtroTipo");
    const filtroNivel = document.getElementById("filtroNivel");
    const btnFiltrar = document.getElementById("btnFiltrar");
    const btnAnt = document.getElementById("btnAnt");
    const btnProx = document.getElementById("btnProx");
    const pagInfo = document.getElementById("pagInfo");
    const resumo = document.getElementById("resumoAlertas");

    let page = 0;
    const size = 20;
    let totalPages = 0;
    const FUSO_BRASIL = "America/Maceio";

    function params() {
        const q = new URLSearchParams();
        q.set("page", String(page));
        q.set("size", String(size));
        if (filtroAno.value) q.set("ano", filtroAno.value);
        if (filtroMes.value) q.set("mes", filtroMes.value);
        if (filtroTipo.value) q.set("tipo", filtroTipo.value);
        if (filtroNivel.value) q.set("nivel", filtroNivel.value);
        return q.toString();
    }

    async function carregarAnos() {
        try {
            const res = await fetch("/api/alertas/anos");
            if (!res.ok) return;
            const anos = await res.json();
            anos.forEach((a) => {
                const opt = document.createElement("option");
                opt.value = a;
                opt.textContent = a;
                filtroAno.appendChild(opt);
            });
        } catch (_) {}
    }

    async function carregarAlertas() {
        if (!tbody) return;
        try {
            const res = await fetch("/api/alertas?" + params());
            if (!res.ok) return;
            const data = await res.json();
            const lista = data.content || [];
            totalPages = data.totalPages || 0;
            page = data.page || 0;

            tbody.innerHTML = "";
            if (!lista.length) {
                tbody.innerHTML = "<tr><td colspan=\"4\">Nenhum alerta neste filtro</td></tr>";
            } else {
                lista.forEach((a) => {
                    const tr = document.createElement("tr");
                    const nivel = (a.nivel || "").toLowerCase();
                    tr.innerHTML = `
                        <td>${a.dataHora ? new Date(a.dataHora).toLocaleString(
                            "pt-BR", { timeZone: FUSO_BRASIL }
                        ) : "--"}</td>
                        <td>${a.tipo ?? "--"}</td>
                        <td>${a.mensagem ?? "--"}</td>
                        <td><span class="badge ${nivel}">${a.nivel ?? "--"}</span></td>
                    `;
                    tbody.appendChild(tr);
                });
            }

            const total = data.totalElements ?? 0;
            pagInfo.textContent = totalPages
                ? `Página ${page + 1} de ${totalPages}`
                : "Página 1";
            if (resumo) {
                resumo.textContent = `${total} registro(s) · mais recentes primeiro · 20 por página`;
            }
            btnAnt.disabled = page <= 0;
            const hasNext = data.hasNext === true || (lista.length >= size && (data.totalPages == null || page + 1 < data.totalPages));
            btnProx.disabled = !hasNext;
        } catch (_) {
            tbody.innerHTML = "<tr><td colspan=\"4\">Falha ao carregar alertas</td></tr>";
        }
    }

    btnFiltrar.addEventListener("click", () => {
        page = 0;
        carregarAlertas();
    });
    btnAnt.addEventListener("click", () => {
        if (page > 0) {
            page -= 1;
            carregarAlertas();
        }
    });
    btnProx.addEventListener("click", () => {
        if (page < totalPages - 1) {
            page += 1;
            carregarAlertas();
        }
    });

    ["filtroAno", "filtroMes", "filtroTipo", "filtroNivel"].forEach((id) => {
        document.getElementById(id).addEventListener("change", () => {
            page = 0;
            carregarAlertas();
        });
    });

    carregarAnos().then(carregarAlertas);
})();
