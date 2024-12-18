import sys
import argparse
import re

from util import *

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Specify the arguments.')
    parser.add_argument('--metadbs', type=str, help="meta addresses", required=True)
    parser.add_argument('--job_name', type=str, help="job name", required=True)
    args = parser.parse_args()
    sid = getProxySQLShardId(args.metadbs, args.job_name)
    print("shard id:" + str(sid))
