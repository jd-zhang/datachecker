#! /usr/bin/env python

import sys
import argparse
import re

from util import *

def get_job_state_main(cdc, metadbs, job_name, dump_tables):
    debug = True
    worker = getCDCPrimary(cdc, debug)
    r = cdcGetJobState(worker, metadbs, job_name, dump_tables, debug)
    print(str(r))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Specify the arguments.')
    parser.add_argument('--cdc', type=str, help="cdc addresses", default="192.168.0.136:18002")
    parser.add_argument('--metadbs', type=str, help="meta addresses", default="192.168.0.16:3306")
    parser.add_argument('--job_name', type=str, help="job name", default="mysql")
    parser.add_argument('--dump_tables', type=str, help="tables to dump", default="cdcdb.*")
    args = parser.parse_args()
    get_job_state_main(args.cdc, args.metadbs, args.job_name, args.dump_tables)
