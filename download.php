<?php
// OBRIGATÓRIO: Sem espaços ou linhas em branco antes do <?php acima!
error_reporting(0);
ini_set('display_errors', 0);

header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, POST, OPTIONS");
header("Access-Control-Allow-Headers: Content-Type");
header("Content-Type: application/json; charset=utf-8");

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    exit(0);
}

$arquivo_biblioteca = __DIR__ . '/biblioteca.json';

if (!file_exists($arquivo_biblioteca)) {
    file_put_contents($arquivo_biblioteca, json_encode([]));
}

// 1. GERENCIAMENTO DAS AÇÕES DA BIBLIOTECA
if (isset($_GET['action'])) {
    $action = $_GET['action'];
    $dados_atuais = json_decode(@file_get_contents($arquivo_biblioteca), true);
    if (!is_array($dados_atuais)) { $dados_atuais = []; }

    if ($action === 'list') {
        echo json_encode(array_values($dados_atuais));
        exit;
    }

    if ($action === 'save') {
        $id = $_GET['id'] ?? '';
        $title = $_GET['title'] ?? '';
        $thumb = $_GET['thumb'] ?? '';
        $duration = $_GET['duration'] ?? '';
        $channel = $_GET['channel'] ?? '';

        if (!empty($id)) {
            $existe = false;
            foreach ($dados_atuais as $item) {
                if ($item['id'] === $id) { $existe = true; break; }
            }
            if (!$existe) {
                $dados_atuais[] = [
                    "id" => $id,
                    "title" => $title,
                    "thumb" => $thumb,
                    "duration" => $duration,
                    "channel" => $channel
                ];
                file_put_contents($arquivo_biblioteca, json_encode($dados_atuais, JSON_PRETTY_PRINT));
            }
        }
        echo json_encode(["success" => true]);
        exit;
    }

    if ($action === 'delete') {
        $id = $_GET['id'] ?? '';
        $novos_dados = [];
        foreach ($dados_atuais as $item) {
            if ($item['id'] !== $id) {
                $novos_dados[] = $item;
            }
        }
        file_put_contents($arquivo_biblioteca, json_encode($novos_dados, JSON_PRETTY_PRINT));
        echo json_encode(["success" => true]);
        exit;
    }
}

// 2. SISTEMA INTELIGENTE DE BUSCA (EXPLORAR) - Reforçado com cURL alternativo
if (isset($_GET['search'])) {
    $search_query = urlencode($_GET['search']);
    $url = "https://www.youtube.com/results?search_query=" . $search_query;
    $html = "";

    if (function_exists('curl_init')) {
        $ch = curl_init();
        curl_setopt($ch, CURLOPT_URL, $url);
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_FOLLOWLOCATION, true);
        curl_setopt($ch, CURLOPT_USERAGENT, 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36');
        curl_setopt($ch, CURLOPT_HTTPHEADER, ['Accept-Language: pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7']);
        curl_setopt($ch, CURLOPT_TIMEOUT, 10);
        curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);
        $html = curl_exec($ch);
        curl_close($ch);
    } 
    
    if (empty($html)) {
        $options = [
            "http" => [
                "header" => "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36\r\n" .
                            "Accept-Language: pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7\r\n",
                "timeout" => 10
            ],
            "ssl" => [
                "verify_peer" => false,
                "verify_peer_name" => false
            ]
        ];
        $context = stream_context_create($options);
        $html = @file_get_contents($url, false, $context);
    }

    if (!$html) {
        echo json_encode([]);
        exit;
    }

    preg_match('/ytInitialData\s*=\s*(\{.+?\});\s*(?:<\/script>|window|var)/s', $html, $matches);
    if (empty($matches[1])) {
        preg_match('/ytInitialData\s*=\s*(\{.*?\});/', $html, $matches);
    }

    if (empty($matches[1])) {
        echo json_encode([]);
        exit;
    }

    $data = json_decode($matches[1], true);
    $results = [];

    try {
        if (isset($data['contents']['twoColumnSearchResultsRenderer']['primaryContents']['sectionListRenderer']['contents'])) {
            $contents = $data['contents']['twoColumnSearchResultsRenderer']['primaryContents']['sectionListRenderer']['contents'][0]['itemSectionRenderer']['contents'];
            
            foreach ($contents as $item) {
                if (isset($item['videoRenderer'])) {
                    $video = $item['videoRenderer'];
                    $id = $video['videoId'] ?? '';
                    if (empty($id)) continue;

                    $title = isset($video['title']['runs'][0]['text']) ? $video['title']['runs'][0]['text'] : 'Música sem título';
                    $channel = isset($video['ownerText']['runs'][0]['text']) ? $video['ownerText']['runs'][0]['text'] : 'Canal Desconhecido';
                    $duration = isset($video['lengthText']['simpleText']) ? $video['lengthText']['simpleText'] : '';
                    $thumb = "https://i.ytimg.com/vi/" . $id . "/hqdefault.jpg";

                    $results[] = [
                        "id" => $id, 
                        "title" => $title, 
                        "channel" => $channel, 
                        "thumb" => $thumb,
                        "duration" => $duration
                    ];
                }
                if (count($results) >= 12) break;
            }
        }
    } catch (Exception $e) { 
        $results = []; 
    }

    echo json_encode($results);
    exit;
}

// 3. STREAMING AUDIO
if (isset($_GET['cache_id'])) {
    header("Content-Type: audio/mpeg");
    $video_id = preg_replace('/[^a-zA-Z0-9_.-]/', '', $_GET['cache_id']);
    $api_conversor = "https://api.vexdh.com/v2/mp3?id=" . $video_id; 
    @readfile($api_conversor);
    exit;
}
echo json_encode(["status" => "online"]);
?>