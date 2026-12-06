#!/usr/bin/env python3
"""Keep app crashes fatal; identify the known launcher resize failure separately."""
import re
import sys
from pathlib import Path


def failures(text, package):
    records = []
    active = {}
    parsed_fatals = 0
    for line in text.splitlines():
        match = re.search(r'\s(\d+)\s+\d+\s+[A-Z]\s+AndroidRuntime:', line)
        if not match:
            continue
        pid = match.group(1)
        if 'FATAL EXCEPTION' in line:
            parsed_fatals += 1
            active[pid] = []
            records.append(active[pid])
        if pid in active:
            active[pid].append(line)
    rejected = []
    for lines in records:
        block = '\n'.join(lines)
        if 'FATAL EXCEPTION' not in block:
            continue
        process = re.search(r'Process:\s*([^,\s]+)', block)
        name = process.group(1) if process else '<unknown>'
        # Display/font resizing can crash the Android 10 launcher, outside our app.
        known_resize = name == 'com.android.launcher3' and 'Position exceeds the bound of this CellLayout' in block
        if not known_resize:
            rejected.append(name)
    if re.search(r'>>>\s*' + re.escape(package) + r'(?=[:\s])', text):
        rejected.append(package + ' (native crash)')
    # Fail closed if log format changed and a fatal exception escaped grouping.
    if text.count('FATAL EXCEPTION') != parsed_fatals:
        rejected.append('<unparsed fatal exception>')
    return rejected


if __name__ == '__main__':
    if sys.argv[1:] == ['--self-test']:
        prefix = '11-16 15:13:24.705 2671 2671 E AndroidRuntime: '
        fixture = prefix + 'FATAL EXCEPTION: main\n' + prefix + 'Process: com.android.launcher3, PID: 2671\n' + prefix + 'Position exceeds the bound of this CellLayout'
        assert not failures(fixture, 'in.bharatempire.game.qa')
        assert failures(fixture.replace('com.android.launcher3', 'in.bharatempire.game.qa'), 'in.bharatempire.game.qa')
        assert failures(fixture.replace('Position exceeds the bound of this CellLayout', 'Other crash'), 'in.bharatempire.game.qa')
        assert failures(prefix + 'FATAL EXCEPTION: main', 'in.bharatempire.game.qa')
        assert failures('DEBUG: >>> in.bharatempire.game.qa:worker <<<', 'in.bharatempire.game.qa')
        assert failures(fixture + '\n' + prefix + 'FATAL EXCEPTION: worker\n' + prefix + 'Process: com.android.launcher3, PID: 2671\n' + prefix + 'Different error', 'in.bharatempire.game.qa')
        assert failures(fixture + '\nFATAL EXCEPTION: unparsed', 'in.bharatempire.game.qa')
        assert failures(fixture + '\n' + fixture.replace('com.android.launcher3', 'in.bharatempire.game.qa:worker'), 'in.bharatempire.game.qa')
        assert not failures('', 'in.bharatempire.game.qa')
        print('PASS: 9 crash classification regression cases')
    else:
        text = Path(sys.argv[1]).read_text(errors='replace')
        rejected = failures(text, sys.argv[2])
        if rejected:
            print('QA_FAILURE: crash gate:', ', '.join(rejected))
            sys.exit(1)
        if 'FATAL EXCEPTION' in text:
            print('::warning::Known emulator launcher CellLayout resize crash retained in crashes.txt; game crash gate passed')
        else:
            print('QA_CRASH_GATE: no fatal exceptions')
