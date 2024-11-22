#! /usr/bin/env python

import sys
import argparse
import re

from util import *

def checkProcess(job_params, params1, params2, src, dest, debug=False):
    if debug:
        print("from %s to %s" % (src, dest))
        print("job_params:\n%s" % str(job_params))
        print("mysql_params:\n%s" % str(mysql_params))
        print("klustron_params:\n%s" % str(klustron_params))
    worker = getCDCPrimary(job_params['cdc'], debug)
    ret = cdcStopDumpJob(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    if debug:
        print("stop dump job at %s : %s" % (str(time.ctime()), str(ret)))
    waitForStopDump(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    if debug:
        time.sleep(50)
    params = params1
    conn1 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
    csr1 = conn1.cursor()
    if src == 'mysql':
        gtid = getMySQLGTID(csr1)
        gtidpos = "-1@%s" % gtid
    else:
        gtids = getKlustronGTIDs(csr1)
        strs = []
        for idp in gtids:
            strs.append("@".join(idp))
        gtidpos = ";".join(strs)
    if debug:
        print("gtidpos:"+gtidpos)
    ret = cdcStopGtidsPos(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  gtidpos, debug)
    if debug:
        print("set stop gtids pos at %s : %s" % (str(time.ctime()), str(ret)))
    waitForGTIDPos(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    params = params2
    conn2 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
    csr2 = conn2.cursor()
    if src == 'mysql':
        csr2.execute('start transaction with snapshot')
    else:
        csr2.execute('start transaction with consistent snapshot')
    ret = cdcStartDispatchWrite(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  debug)
    if debug:
        print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
    tbs=getTableNamesCursor(csr1)
    for tb in tbs:
        if tb == 'kunlun_cdc_dump_state':
            continue
        reobj = re.match(job_params['dump_tables'], '%s.%s' % (mysql_params['db'], tb))
        if reobj is not None:
            print('checking table %s' % tb)
            cols = getColNamesCursor(csr1,  tb)
            colist=",".join(cols)
            compareTableCursor(csr1, csr2, tb, colist)
    csr2.close()
    csr1.close()
    conn2.close()
    conn1.close()

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Specify the arguments.')
    parser.add_argument('--cdc', type=str, help="cdc addresses", required=True)
    parser.add_argument('--metadbs', type=str, help="meta addresses", required=True)
    parser.add_argument('--job_name', type=str, help="job name", required=True)
    parser.add_argument('--dump_tables', type=str, help="tables to dump", required=True)
    parser.add_argument('--mysql_host', type=str, help="mysql host/ip", default="192.168.0.16")
    parser.add_argument('--mysql_port', type=int, help="mysql port", default=3306)
    parser.add_argument('--mysql_user', type=str, help="mysql user", default="cdcuser")
    parser.add_argument('--mysql_pass', type=str, help="mysql password", default="cdcpasswd")
    parser.add_argument('--mysql_db', type=str, help="mysql database name", default="cdcdb")
    parser.add_argument('--klustron_host', type=str, help="klustron computing node host/ip", default="192.168.0.110")
    parser.add_argument('--klustron_port', type=int, help="klustron computing node port(MySQL protocol)", default=47002)
    parser.add_argument('--klustron_user', type=str, help="klustron computing node user", default="abc")
    parser.add_argument('--klustron_pass', type=str, help="klustron computing node password", default="abc")
    parser.add_argument('--klustron_db', type=str, help="klustron database name", default="cdcdb")
    parser.add_argument('--src', type=str, help="source", default="mysql")
    parser.add_argument('--dest', type=str, help="destination", default="klustron")
    parser.add_argument('--debug', help="whether to turn on debug", default=False, action='store_true')
    args = parser.parse_args()
    job_params = {
            "cdc": args.cdc,
            "metadbs": args.metadbs,
            "job_name": args.job_name,
            "dump_tables": args.dump_tables
            }
    mysql_params = {
            "host": args.mysql_host,
            "port": args.mysql_port,
            "user": args.mysql_user,
            "password": args.mysql_pass,
            "db": args.mysql_db
            }
    klustron_params = {
            "host": args.klustron_host,
            "port": args.klustron_port,
            "user": args.klustron_user,
            "password": args.klustron_pass,
            "db": args.klustron_db
            }
    if args.src == "mysql" and args.dest == "klustron":
        checkProcess(job_params, mysql_params, klustron_params, args.src, args.dest, args.debug)
    elif args.src == 'klustron' and args.dest == 'mysql':
        checkProcess(job_params, klustron_params, mysql_params, args.src, args.dest, args.debug)
    else:
        print("bad direction from %s to %s" % (args.src, args.dest))
        sys.exit(1)
