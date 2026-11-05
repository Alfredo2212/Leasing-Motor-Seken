#!/bin/bash
cd "$(dirname "$0")"
./scripts/package-prod.sh
open motokredit_prod
