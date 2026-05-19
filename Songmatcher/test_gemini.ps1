$apiKey = "AIzaSyC2XXcVd5SFcmYtz3zL9wrazhyI8MYjgFc"
$url = "https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey"

try {
    $response = Invoke-RestMethod -Uri $url -Method Get
    Write-Host "Available Models:"
    $response.models | ForEach-Object { Write-Host $_.name }
} catch {
    Write-Host "Error!"
    Write-Host $_.Exception.Message
}
