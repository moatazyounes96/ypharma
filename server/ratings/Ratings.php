<?php
declare(strict_types=1);
namespace Pharmadex\Ratings;
if (is_file(__DIR__.'/../src/Access.php')) { require_once __DIR__.'/../src/Access.php'; }
use Pharmadex\Community\Identity;
final class RatingError extends \RuntimeException {}
final class Ratings {
 private \PDO $db;
 public function __construct(\PDO $db){$this->db=$db;}
 private static function pair(string $drug,string $revision):void {
  if(!preg_match('/^[A-Za-z0-9_-]{1,64}$/D',$drug)||!preg_match('/^[a-f0-9]{64}$/D',$revision)) throw new RatingError('INVALID_INPUT');
 }
 public function rate(Identity $actor,string $drug,string $revision,int $rating,?string $comment=null):void {
  self::pair($drug,$revision);if($rating<1||$rating>5)throw new RatingError('INVALID_RATING');
  $cLen=$comment===null?0:(function_exists('mb_strlen')?mb_strlen(trim($comment),'UTF-8'):strlen(trim($comment)));
  if($comment!==null&&(trim($comment)===''||$cLen>4000))throw new RatingError('INVALID_COMMENT');
  $this->db->beginTransaction();
  try {
   $q=$this->db->prepare('SELECT accepting_ratings FROM pd_rating_revisions WHERE drug_id=? AND information_revision=? FOR UPDATE');$q->execute([$drug,$revision]);
   if((int)$q->fetchColumn()!==1)throw new RatingError('REVISION_CLOSED');
   $rl=$this->db->prepare('SELECT updated_at FROM pd_information_ratings WHERE user_id=? AND updated_at > (CURRENT_TIMESTAMP(6) - INTERVAL 10 SECOND) LIMIT 1');$rl->execute([$actor->id]);
   if($rl->fetchColumn()!==false)throw new RatingError('RATE_LIMITED');
   $q=$this->db->prepare('INSERT INTO pd_information_ratings(user_id,drug_id,information_revision,rating) VALUES(?,?,?,?) ON DUPLICATE KEY UPDATE rating=VALUES(rating),updated_at=CURRENT_TIMESTAMP(6)');
   $q->execute([$actor->id,$drug,$revision,$rating]);
   if($comment!==null){
    $q=$this->db->prepare("INSERT INTO pd_information_rating_comments(user_id,drug_id,information_revision,body,status) VALUES(?,?,?,?,'pending') ON DUPLICATE KEY UPDATE body=VALUES(body),status='pending',updated_at=CURRENT_TIMESTAMP(6)");
    $q->execute([$actor->id,$drug,$revision,trim($comment)]);
   }
   $this->db->commit();
  } catch(\Throwable $e){if($this->db->inTransaction())$this->db->rollBack();throw $e;}
 }
 public function summary(string $drug,string $revision,?Identity $actor=null):array {
  self::pair($drug,$revision);
  $q=$this->db->prepare('SELECT COUNT(*) rating_count, ROUND(AVG(rating),2) average_rating FROM pd_information_ratings WHERE drug_id=? AND information_revision=?');$q->execute([$drug,$revision]);$r=$q->fetch(\PDO::FETCH_ASSOC);
  $mine=null;$comments=[];
  if($actor!==null){$q=$this->db->prepare('SELECT rating FROM pd_information_ratings WHERE user_id=? AND drug_id=? AND information_revision=?');$q->execute([$actor->id,$drug,$revision]);$v=$q->fetchColumn();$mine=$v===false?null:(int)$v;}
  $q=$this->db->prepare("SELECT c.body,c.status,r.rating FROM pd_information_rating_comments c JOIN pd_information_ratings r ON r.user_id=c.user_id AND r.drug_id=c.drug_id AND r.information_revision=c.information_revision WHERE c.drug_id=? AND c.information_revision=? AND (c.status='published' OR c.user_id=?) ORDER BY c.updated_at DESC LIMIT 20");
  $q->execute([$drug,$revision,$actor===null?'':$actor->id]);$comments=$q->fetchAll(\PDO::FETCH_ASSOC);
  return ['rating_count'=>(int)$r['rating_count'],'average_rating'=>$r['average_rating']===null?null:(float)$r['average_rating'],'my_rating'=>$mine,'comments'=>$comments];
 }
}
