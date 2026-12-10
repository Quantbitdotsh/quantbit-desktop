# valueCore integration test on local anvil

The Kotlin integration tests are skipped unless the `ANVIL_*` variables are set. They use public anvil keys only.

## 1. Start anvil

```bash
anvil --chain-id 46630 --block-time 1
```

| Role | Address | Private key |
|---|---|---|
| Owner | `0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266` | `0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80` |
| Controller owner | `0x70997970C51812dc3A010C7d01b50e0d17dc79C8` | `0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d` |
| Recipient | `0x3C44CdDdB6a900fa2b585dd299e03d12FA4293BC` | — |

## 2. Deploy factory and token

From `quantbit-contracts`:

```bash
export RPC_URL_46630=http://127.0.0.1:8545
export DEPLOYER_PRIVATE_KEY=0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80
script/deploy.sh

forge create test/mocks/MockERC20.sol:MockERC20 \
  --rpc-url http://127.0.0.1:8545 \
  --private-key 0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80 \
  --chain 46630 --broadcast \
  --constructor-args "USD Coin" "USDC" 6

cast send <TOKEN> "mint(address,uint256)" \
  0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266 2000000 \
  --rpc-url http://127.0.0.1:8545 \
  --private-key 0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80

cast send <TOKEN> "mint(address,uint256)" \
  0x70997970C51812dc3A010C7d01b50e0d17dc79C8 2000000 \
  --rpc-url http://127.0.0.1:8545 \
  --private-key 0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80
```

## 3. Run the Kotlin tests

From `quantbit-desktop`:

```bash
ANVIL_RPC=http://127.0.0.1:8545 \
ANVIL_FACTORY=<FACTORY> \
ANVIL_TOKEN=<TOKEN> \
ANVIL_RECIPIENT=0x3C44CdDdB6a900fa2b585dd299e03d12FA4293BC \
ANVIL_OWNER_PK=0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80 \
ANVIL_CONTROLLER_PK=0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d \
./gradlew :valueCore:test --tests "com.quantbit.valuecore.AnvilIntegrationTest" \
  :desktopApp:desktopTest --tests "com.quantbit.desktop.vault.VaultControllerIntegrationTest"
```

Use a fresh chain for each run: both tests create a Safe for their owner.

## What it covers

1. Create a Safe with H100 through the factory.
2. Approve and deposit 1 USDC through commit-reveal.
3. Transfer 0.5 USDC to the recipient.
4. Withdraw 0.5 USDC and check receipt and underlying balances.

`VaultControllerIntegrationTest` drives the same flow through `VaultController`, including the backup file, DPAPI-free key store and the deposit/transfer/withdraw action methods.

`./gradlew check` runs the same suites without the integration tests when the variables are absent. The DPAPI secret store test runs only on Windows.

## Run the Vault UI against the local anvil

The Vault reads its chain settings from system properties or environment variables:

| Setting | System property | Environment variable |
|---|---|---|
| JSON-RPC URL | `quantbit.vault.rpc` | `QUANTBIT_VAULT_RPC` |
| Factory address | `quantbit.vault.factory` | `QUANTBIT_VAULT_FACTORY` |
| Tokens (`address:symbol:decimals,...`) | `quantbit.vault.tokens` | `QUANTBIT_VAULT_TOKENS` |
| Deploy block for history | `quantbit.vault.deployBlock` | `QUANTBIT_VAULT_DEPLOY_BLOCK` |

From `quantbit-desktop`, with the fixture from section 2 running:

```bash
QUANTBIT_VAULT_RPC=http://127.0.0.1:8545 \
QUANTBIT_VAULT_FACTORY=<FACTORY> \
QUANTBIT_VAULT_TOKENS=<TOKEN>:USDC:6 \
QUANTBIT_VAULT_DEPLOY_BLOCK=0 \
./gradlew :desktopApp:run
```

Open the Vault channel in the rail. Create a Safe with the funded anvil wallet, confirm the backup, then deposit, transfer and withdraw. History appears after the deploy block is set.
