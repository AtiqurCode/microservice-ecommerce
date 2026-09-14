#!/bin/sh
set -e

if [ -z "$APP_KEY" ]; then
  echo "APP_KEY is missing. Set AUTH_APP_KEY / ORDER_APP_KEY in the root .env."
  exit 1
fi

php artisan migrate --force --no-interaction
php artisan db:seed --force --no-interaction
exec php artisan serve --host=0.0.0.0 --port=8000
