<?php
declare(strict_types=1);
namespace Pharmadex\Ratings;
require_once __DIR__.'/Ratings.php';
use Pharmadex\Community\{SupabaseIdentityVerifier,AccessError};
final class CurlTransport {
 public static function request(string $url,array $headers):array {
  $ch=curl_init($url);if($ch===false)throw new \RuntimeException('transport');$body='';
  curl_setopt_array($ch,[CURLOPT_FOLLOWLOCATION=>false,CURLOPT_CONNECTTIMEOUT=>5,CURLOPT_TIMEOUT=>10,CURLOPT_SSL_VERIFYPEER=>true,CURLOPT_SSL_VERIFYHOST=>2,CURLOPT_PROTOCOLS=>CURLPROTO_HTTPS,CURLOPT_HTTPHEADER=>array_map(fn($k,$v)=>$k.': '.$v,array_keys($headers),array_values($headers)),CURLOPT_WRITEFUNCTION=>static function($ch,string $chunk)use(&$body):int{if(strlen($body)+strlen($chunk)>65536)return 0;$body.=$chunk;return strlen($chunk);}]);
  try{$ok=curl_exec($ch);if($ok===false)throw new \RuntimeException('transport');return ['status'=>(int)curl_getinfo($ch,CURLINFO_RESPONSE_CODE),'body'=>$body];}finally{curl_close($ch);}
 }
}
final class RatingHttp {
 private Ratings $ratings;private SupabaseIdentityVerifier $auth;
 public function __construct(Ratings $ratings,SupabaseIdentityVerifier $auth){$this->ratings=$ratings;$this->auth=$auth;}
 public function handle(string $method,?string $authorization,?string $contentType,string $body):array {
  if(!in_array($method,['POST','PUT'],true))return [405,['error'=>'METHOD_NOT_ALLOWED']];
  if(strlen($body)>16384)return [413,['error'=>'BODY_TOO_LARGE']];
  if(strtolower(trim(explode(';',$contentType??'',2)[0]))!=='application/json')return [415,['error'=>'JSON_REQUIRED']];
  try{
   $p=json_decode($body,false,8,JSON_THROW_ON_ERROR);if(!$p instanceof \stdClass)throw new RatingError('INVALID_INPUT');$p=get_object_vars($p);
   $required=$method==='PUT'?['drug_id','information_revision','rating']:['drug_id','information_revision'];$comment=$p['comment']??null;if(array_key_exists('comment',$p)){if($method!=='PUT'||!is_string($comment))throw new RatingError('INVALID_COMMENT');unset($p['comment']);}$keys=array_keys($p);sort($keys);sort($required);if($keys!==$required||!is_string($p['drug_id'])||!is_string($p['information_revision']))throw new RatingError('INVALID_INPUT');
   $identity=null;if($authorization!==null&&$authorization!=='')$identity=$this->auth->verify($authorization);
   if($method==='PUT'){
    if(!is_int($p['rating']))throw new RatingError('INVALID_RATING');
    $identity=$identity??$this->auth->verify($authorization);$this->ratings->rate($identity,$p['drug_id'],$p['information_revision'],$p['rating'],$comment);
   }
   return [200,$this->ratings->summary($p['drug_id'],$p['information_revision'],$identity)];
  }catch(AccessError $e){return [$e->errorCode==='AUTH_REQUIRED'?401:503,['error'=>$e->errorCode]];}
  catch(RatingError|\JsonException $e){return [400,['error'=>$e instanceof RatingError?$e->getMessage():'INVALID_INPUT']];}
  catch(\Throwable $e){error_log('[pharmadex-ratings] '.$e->getMessage());return [503,['error'=>'SERVICE_UNAVAILABLE']];}
 }
}
