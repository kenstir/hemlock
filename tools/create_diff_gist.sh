#!/bin/bash -

### handle arguments

tag=
target=HEAD
title=
file=docs/RELEASE_NOTES.md

case $# in
3)
    app="$1"
    tag="$2"
    title="$3"
    ;;
*)
    echo "usage: $0 app_name tag gist_title"
    echo "  e.g. $0 pines pines_v4.8.0.5 'PINES Q426 iOS Changes'"
    exit 1
esac

### git diff

set -e

git diff $tag $target -- $file

echo
#read -p 'Create gist [n] ? ' ans
ans=y
case "$ans" in
[Yy]*)
    ;;
*)
    echo gist not created.
    exit 1
    ;;
esac

# create the gist

git diff $tag $target -- $file \
    | gh gist create - -f ${app}_android_changes.diff -d "$title" -w
