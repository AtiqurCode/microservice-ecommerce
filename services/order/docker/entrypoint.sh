#!/bin/sh
set -e

if [ -z "$APP_KEY" ]; then
  echo "APP_KEY is missing. Set AUTH_APP_KEY / ORDER_APP_KEY in the root .env."
  exit 1
fi

php artisan migrate --force --no-interaction
php artisan db:seed --force --no-interaction
nohup php artisan orders:consume-stock-events >/proc/1/fd/1 2>/proc/1/fd/2 &
nohup php artisan orders:consume-payment-events >/proc/1/fd/1 2>/proc/1/fd/2 &
exec php artisan serve --host=0.0.0.0 --port=8000
