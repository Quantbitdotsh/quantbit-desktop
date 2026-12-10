# valueCore integration test on local anvil

The Kotlin integration test is skipped unless the `ANVIL_*` variables are set. It uses public anvil keys only.

## 1. Start anvil

```bash
anvil --chain-id 46630 --block-time 1
```

| Role | Address | Private key |
|---|---|---|
| Owner | `0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266` | `0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80` |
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
```

## 3. Run the Kotlin test

From `quantbit-desktop`:

```bash
ANVIL_RPC=http://127.0.0.1:8545 \
ANVIL_FACTORY=<FACTORY> \
ANVIL_TOKEN=<TOKEN> \
ANVIL_RECIPIENT=0x3C44CdDdB6a900fa2b585dd299e03d12FA4293BC \
ANVIL_OWNER_PK=0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80 \
./gradlew :valueCore:test --tests "com.quantbit.valuecore.AnvilIntegrationTest"
```

## What it covers

1. Create a Safe with H100 through the factory.
2. Approve and deposit 1 USDC through commit-reveal.
3. Transfer 0.5 USDC to the recipient.
4. Withdraw 0.5 USDC and check receipt and underlying balances.

`./gradlew check` runs the same suite without the integration test when the variables are absent. The DPAPI secret store test runs only on Windows.
