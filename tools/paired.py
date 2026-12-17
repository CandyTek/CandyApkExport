"""Run the opt-in two-device transfer regression with prebuilt isolated Debug APKs."""
import argparse
import concurrent.futures
import ipaddress
import time

from device import Device, NS, RUNNER, apk, instrumentation_passed, run_cli


def run(device, role, peer):
    output = device.shell("am", "instrument", "-w", "-e", "role", role, "-e", "peer", peer,
                          "-e", "class", NS + ".transfer.PairedTransferTest#paired", RUNNER, timeout=180)
    if not instrumentation_passed(output) or "OK (1 test)" not in output:
        raise RuntimeError(role + " failed\n" + output)
    print(role, "passed")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("sender", type=ipaddress.IPv4Address)
    parser.add_argument("receiver", type=ipaddress.IPv4Address)
    args = parser.parse_args()
    if args.sender == args.receiver:
        parser.error("Choose two different devices")
    sender, receiver = Device(str(args.sender)), Device(str(args.receiver))
    sender.connect()
    receiver.connect()
    app, tests = apk("debug"), apk("androidTest/debug")
    with sender.installed(app, tests), receiver.installed(app, tests):
        with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
            listen = pool.submit(run, receiver, "receiver", str(args.sender))
            time.sleep(3)
            run(sender, "sender", str(args.receiver))
            listen.result()


if __name__ == "__main__":
    run_cli(main)
