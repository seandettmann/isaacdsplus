#!/usr/bin/env python3
"""Validate APK signing identity from apksigner's verified certificate report."""
import argparse
import re
import sys
from pathlib import Path


def fingerprint(value):
    value = value.strip().replace(':', '').lower()
    if not re.fullmatch(r'[0-9a-f]{64}', value):
        raise ValueError('Expected a SHA-256 certificate fingerprint')
    return value


def verify(report, expected):
    lines = re.findall(r'^Signer #([0-9]+) certificate SHA-256 digest: ([0-9a-fA-F:]+)\s*$', report, re.M)
    if len(lines) != 1 or lines[0][0] != '1':
        raise ValueError('Exactly one APK signer required')
    actual = fingerprint(lines[0][1])
    if expected is not None and actual != fingerprint(expected):
        raise ValueError('APK signing identity mismatch; refusing artifact')
    return actual


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('report', type=Path)
    g = p.add_mutually_exclusive_group(required=True)
    g.add_argument('--expected')
    g.add_argument('--disposable', action='store_true')
    a = p.parse_args()
    try:
        if a.report.stat().st_size > 65536:
            raise ValueError('Report too large')
        print(verify(a.report.read_text(), a.expected))
    except (OSError, ValueError) as e:
        p.error(str(e))

if __name__ == '__main__':
    main()
