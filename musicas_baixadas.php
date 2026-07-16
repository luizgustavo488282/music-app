<?php
// Desativa exibição de erros textuais para não quebrar o cabeçalho JSON
error_reporting(0);
ini_set('display_errors', 0);

header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, POST, OPTIONS");
header("Access-Control-Allow-Headers: Content-Type");
header("Content-Type: application/json; charset=utf-8");

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    exit(0);
}

$arquivo_db = __DIR__ . '/biblioteca.json';
$action = $_GET['action'] ?? '';

// Garante que o arquivo exista e esteja estruturado corretamente
if (!file_exists($arquivo_db)) {
    @file_put_contents($arquivo_db, json_encode([], JSON_PRETTY_PRINT));
}

if ($action === 'save') {
    $id = $_GET['id'] ?? '';
    $title = $_GET['title'] ?? 'Música Sem Título';
    $thumb = $_GET['thumb'] ?? '';
    $duration = $_GET['duration'] ?? '';

    if (empty($id)) {
        echo json_encode(["status" => "error", "message" => "ID ausente"]);
        exit;
    }

    $conteudo = @file_get_contents($arquivo_db);
    $biblioteca = json_decode($conteudo, true);
    if (!is_array($biblioteca)) {
        $biblioteca = [];
    }

    $biblioteca[$id] = [
        "id" => $id,
        "title" => $title,
        "thumb" => $thumb,
        "duration" => $duration,
        "saved_at" => time()
    ];

    @file_put_contents($arquivo_db, json_encode($biblioteca, JSON_PRETTY_PRINT));
    echo json_encode(["status" => "success", "message" => "Salvo com sucesso"]);
    exit;
}

if ($action === 'delete') {
    $id = $_GET['id'] ?? '';

    if (empty($id)) {
        echo json_encode(["status" => "error", "message" => "ID ausente"]);
        exit;
    }

    $conteudo = @file_get_contents($arquivo_db);
    $biblioteca = json_decode($conteudo, true);
    if (!is_array($biblioteca)) {
        $biblioteca = [];
    }

    if (isset($biblioteca[$id])) {
        unset($biblioteca[$id]);
        @file_put_contents($arquivo_db, json_encode($biblioteca, JSON_PRETTY_PRINT));
        echo json_encode(["status" => "success", "message" => "Removido com sucesso"]);
    } else {
        echo json_encode(["status" => "error", "message" => "Música não encontrada"]);
    }
    exit;
}

if ($action === 'list') {
    $conteudo = @file_get_contents($arquivo_db);
    $biblioteca = json_decode($conteudo, true);
    
    if (!is_array($biblioteca) || empty($biblioteca)) {
        echo json_encode([]);
        exit;
    }
    
    $lista = array_values($biblioteca);
    
    // Mostra as mais recentes primeiro
    usort($lista, function($a, $b) {
        return ($b['saved_at'] ?? 0) <=> ($a['saved_at'] ?? 0);
    });
    
    echo json_encode($lista);
    exit;
}

// Resposta caso nenhuma ação válida seja informada
echo json_encode(["status" => "error", "message" => "Ação inválida"]);
exit;
?>