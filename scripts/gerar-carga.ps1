
# Gerador de carga - Projeto Rota Vital
# Realiza requisicoes periodicas para manter as metricas HTTP atualizadas.

$url = "http://localhost:8080/actuator/health"
$intervalo = 2

Write-Host "Gerador de carga iniciado."
Write-Host "Aplicacao: $url"
Write-Host "Intervalo: $intervalo segundos"
Write-Host "Pressione Ctrl+C para encerrar."
Write-Host ""

while ($true) {
    try {
        $resposta = Invoke-WebRequest `
            -Uri $url `
            -Method GET `
            -UseBasicParsing `
            -TimeoutSec 10

        $horario = Get-Date -Format "HH:mm:ss"

        Write-Host "[$horario] HTTP $($resposta.StatusCode) - Aplicacao respondendo"
    }
    catch {
        $horario = Get-Date -Format "HH:mm:ss"
        Write-Host "[$horario] ERRO - $($_.Exception.Message)"
    }

    Start-Sleep -Seconds $intervalo
}
