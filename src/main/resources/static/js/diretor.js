async function carregar() {
    try {
        const res = await fetch("/dashboard/resumo");
        if (!res.ok) return;
        const data = await res.json();

        const media = document.getElementById("media");
        const alertas = document.getElementById("alertas");
        const qualidade = document.getElementById("qualidade");
        const status = document.getElementById("status");

        media.textContent = Number(data.mediaTemperatura ?? 0).toFixed(1) + " °C";
        alertas.textContent = data.totalAlertas ?? 0;
        qualidade.textContent = data.qualidadeMedia ?? 0;

        const s = data.statusSistema || "--";
        status.textContent = s;
        status.className = "metric-value " + (
            s === "OK" ? "ok" : s === "ALERTA" ? "alerta" : s === "CRÍTICO" ? "critico" : ""
        );
    } catch (_) {}
}

carregar();
setInterval(carregar, 5000);
