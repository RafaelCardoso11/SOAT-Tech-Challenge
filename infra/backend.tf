# O bucket é informado no init (ver init.sh), porque o nome depende da conta AWS em uso.
terraform {
  backend "s3" {
    key          = "oficina/terraform.tfstate"
    region       = "us-east-1"
    encrypt      = true
    use_lockfile = true
  }
}
