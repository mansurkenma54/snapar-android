#!/usr/bin/env bash
# R2 қосылғаннан кейін бір рет жүргізіледі:
#   1) media bucket құрады
#   2) бумадағы 16 суретті R2-ге жүктейді
#   3) D1-дегі орындар/маршруттар/посттардың сурет URL-дерін толтырады
#
# Пайдалану:
#   cd backend/sai-worker && bash setup-media.sh
#
# Алдымен Cloudflare дашбордында R2 қосулы болуы керек:
#   https://dash.cloudflare.com/1349ef312f94d445a2f584866c40abe6/r2

set -e

BUCKET="snapar-media"
BASE_URL="https://snapar-sai.snapar.workers.dev/media/places"
DRAWABLES="../../app/src/main/res/drawable-nodpi"

echo "==> R2 bucket құру"
npx wrangler r2 bucket create "$BUCKET" || echo "(bucket бұрыннан бар болуы мүмкін — жалғастырамыз)"

echo "==> Суреттерді жүктеу"
for file in "$DRAWABLES"/*.jpg; do
  name=$(basename "$file")
  echo "    $name"
  npx wrangler r2 object put "$BUCKET/places/$name" --file="$file" --content-type=image/jpeg --remote
done

echo "==> wrangler.toml-ға R2 binding қосу (қолмен, әлі жоқ болса):"
cat <<'TOML'

[[r2_buckets]]
binding = "MEDIA"
bucket_name = "snapar-media"

TOML
read -p "wrangler.toml жаңартылды ма? Enter басыңыз... " _

echo "==> Worker деплой"
npx wrangler deploy

echo "==> D1-дегі сурет URL-дерін толтыру"
npx wrangler d1 execute snapar --remote -y --command "
UPDATE places SET image_url = '$BASE_URL/' || CASE id
  WHEN 1 THEN 'kolsay.jpg'   WHEN 2 THEN 'medeu.jpg'
  WHEN 3 THEN 'charyn.jpg'   WHEN 4 THEN 'charyn.jpg'
  WHEN 5 THEN 'big_almaty_lake.jpg' WHEN 6 THEN 'bektau.jpg'
  WHEN 7 THEN 'kolsay.jpg'   WHEN 8 THEN 'baiterek.jpg'
  WHEN 9 THEN 'charyn.jpg'   WHEN 10 THEN 'medeu.jpg'
  WHEN 11 THEN 'akmeshit.jpg' WHEN 12 THEN 'akmeshit.jpg'
  ELSE 'kolsay.jpg' END;
UPDATE routes SET image_url = '$BASE_URL/route_kolsay.jpg' WHERE id = 101;
UPDATE routes SET image_url = '$BASE_URL/route_charyn.jpg' WHERE id = 102;
UPDATE posts SET image_url = '$BASE_URL/community_1.jpg' WHERE id = 'p1';
UPDATE posts SET image_url = '$BASE_URL/community_2.jpg' WHERE id = 'p2';
UPDATE posts SET image_url = '$BASE_URL/community_3.jpg' WHERE id = 'p3';
"

echo "==> Дайын. Тексеру:"
echo "    curl -s $BASE_URL/kolsay.jpg -o /dev/null -w '%{http_code}\n'"
