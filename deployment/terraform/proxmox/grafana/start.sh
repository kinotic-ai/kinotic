#!/bin/sh
# Grafana's entrypoint on the development server (monitoring.tf): puts Kinotic's logo and colors on the alert
# email, then starts Grafana.
#
# Grafana has no supported way to style that email, and its template is internal, so none of it is kept here.
# Each start rewrites the installed version's own template, its logo, colors and footer, and leaves out the raw
# values of the alert's queries. GF_EMAILS_TEMPLATES_PATTERN loads the copy after the original. When a new
# version's template no longer holds something this rewrites, the copy is left out and Grafana sends its own email.
stock=/usr/share/grafana/public/emails/ng_alert_notification.html
branded=/var/lib/grafana/kinotic-emails/ng_alert_notification.html

brand() {
  # The look of Kinotic's own emails (kinotic-domain/src/main/resources/templates/email)
  set -- \
    'https://grafana.com/static/assets/img/logo_new_transparent_light_400x100.png' 'https://kinotic.ai/images/kinotic-wordmark.png' \
    '<img alt src=' '<img alt="Kinotic" src=' \
    '<td style="width:200px;">' '<td style="width:158px;">' \
    'width="200" height="auto"' 'width="158" height="28"' \
    '<body style="' '<body bgcolor="#171717" style="background-color:#171717;' \
    '<div class="canvas" style="background-color: #fff;"' '<div class="canvas" style="background-color: #171717; border-top: 2px solid #28FEB4;"' \
    'background-color: #FFF;' 'background-color: #171717;' \
    '#F4F5F5' '#2A2A2A' \
    '#e4e5e6' '#2A2A2A' \
    '#000000' '#FFFFFF' \
    '#91929e' '#AFAFB4' \
    '#3D71D9' '#FF2D7A' \
    '#6E9FFF' '#28FEB4' \
    '{{ if .Values }}' '{{ if false }}' \
    '&copy; {{ now | date "2006" }} Grafana Labs. Sent by' 'Sent by' \
    'Grafana v{{ .BuildVersion }}</a>' 'Kinotic monitoring</a>'
  script=
  while [ $# -gt 0 ]; do
    grep -qF -- "$1" "$stock" || { echo "kinotic: Grafana's alert email no longer holds: $1" >&2; return 1; }
    # . and * are the only characters above that a basic regular expression reads as more than themselves
    script="$script
s~$(printf %s "$1" | sed 's/[.*]/\\&/g')~$(printf %s "$2" | sed 's/&/\\&/g')~g"
    shift 2
  done
  mkdir -p "${branded%/*}" && sed "$script" "$stock" > "$branded.tmp" && mv "$branded.tmp" "$branded"
}

rm -f "$branded"
brand || echo "kinotic: alert emails keep Grafana's own look" >&2
exec /run.sh "$@"
